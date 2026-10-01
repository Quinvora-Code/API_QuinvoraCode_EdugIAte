package com.quinvoracode.iecmcr.assistant.gemini;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.quinvoracode.iecmcr.assistant.config.AssistantProperties;
import com.quinvoracode.iecmcr.assistant.exception.AssistantUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class GeminiClientImpl implements GeminiClient {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:streamGenerateContent?alt=sse";
    private static final String DATA_PREFIX = "data:";

    private final AssistantProperties properties;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public GeminiTurn stream(GeminiRequest request, Consumer<String> onText) {
        if (!properties.configured()) {
            throw new AssistantUnavailableException("El asistente no esta configurado: falta GEMINI_API_KEY.");
        }
        try {
            return send(request, onText, true);
        } catch (ThinkingNotSupportedException e) {
            return send(request, onText, false);
        }
    }

    private GeminiTurn send(GeminiRequest request, Consumer<String> onText, boolean withThinking) {
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(ENDPOINT.formatted(request.model())))
                .timeout(Duration.ofSeconds(properties.requestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", properties.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(body(request, withThinking), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<Stream<String>> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() >= 400) {
                throw failure(response, withThinking);
            }
            return read(response.body(), onText);
        } catch (IOException e) {
            log.warn("Fallo la conexion con el modelo: {}", e.getMessage());
            throw new AssistantUnavailableException("No pude conectarme con el servicio de IA. Intenta de nuevo.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssistantUnavailableException("La consulta al asistente fue interrumpida.");
        }
    }

    private GeminiTurn read(Stream<String> lines, Consumer<String> onText) {
        List<JsonNode> modelParts = new ArrayList<>();
        List<FunctionCall> calls = new ArrayList<>();

        lines.filter(line -> line.startsWith(DATA_PREFIX))
                .map(line -> line.substring(DATA_PREFIX.length()).trim())
                .filter(payload -> !payload.isEmpty() && !"[DONE]".equals(payload))
                .forEach(payload -> {
                    JsonNode chunk = parse(payload);
                    if (chunk == null) {
                        return;
                    }
                    for (JsonNode part : parts(chunk)) {
                        modelParts.add(part);
                        JsonNode call = part.get("functionCall");
                        if (call != null && call.hasNonNull("name")) {
                            calls.add(new FunctionCall(call.get("name").asText(), call.path("args")));
                        } else if (part.hasNonNull("text") && !part.path("thought").asBoolean(false)) {
                            String text = part.get("text").asText();
                            if (!text.isEmpty()) {
                                onText.accept(text);
                            }
                        }
                    }
                });

        return new GeminiTurn(modelParts, calls);
    }

    private List<JsonNode> parts(JsonNode chunk) {
        JsonNode parts = chunk.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray()) {
            return List.of();
        }
        List<JsonNode> result = new ArrayList<>(parts.size());
        parts.forEach(result::add);
        return result;
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JacksonException e) {
            log.debug("Fragmento del modelo ilegible: {}", payload);
            return null;
        }
    }

    private String body(GeminiRequest request, boolean withThinking) {
        ObjectNode root = objectMapper.createObjectNode();

        ObjectNode instruction = root.putObject("systemInstruction");
        instruction.putArray("parts").addObject().put("text", request.systemInstruction());

        ArrayNode contents = root.putArray("contents");
        request.contents().forEach(contents::add);

        if (request.functionDeclarations() != null && !request.functionDeclarations().isEmpty()) {
            ArrayNode declarations = root.putArray("tools").addObject().putArray("functionDeclarations");
            request.functionDeclarations().forEach(declarations::add);
        }

        ObjectNode generation = root.putObject("generationConfig");
        generation.put("maxOutputTokens", request.maxOutputTokens());
        if (withThinking && request.thinkingLevel() != null) {
            generation.putObject("thinkingConfig").put("thinkingLevel", request.thinkingLevel());
        }

        return root.toString();
    }

    private RuntimeException failure(HttpResponse<Stream<String>> response, boolean withThinking) {
        String detail = response.body().limit(20).reduce("", (acc, line) -> acc + line);
        int status = response.statusCode();
        log.warn("El modelo respondio {}: {}", status, detail.substring(0, Math.min(detail.length(), 300)));

        if (status == 400 && withThinking && detail.toLowerCase().contains("thinking")) {
            return new ThinkingNotSupportedException();
        }
        if (status == 429 || status == 503) {
            return new AssistantUnavailableException(
                    "El asistente esta atendiendo muchas consultas. Intenta de nuevo en unos segundos.");
        }
        if (status == 401 || status == 403) {
            return new AssistantUnavailableException("La clave del servicio de IA no es valida.");
        }
        return new AssistantUnavailableException("El servicio de IA no pudo responder. Intenta de nuevo.");
    }

    /** El modelo no admite el nivel de pensamiento enviado: se reintenta sin el. */
    private static class ThinkingNotSupportedException extends RuntimeException {
    }
}
