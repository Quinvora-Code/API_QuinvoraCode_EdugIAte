package com.quinvoracode.iecmcr.assistant.gemini;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.function.Consumer;

/**
 * Acceso al modelo de lenguaje. La respuesta llega en fragmentos para mostrarla mientras se escribe.
 */
public interface GeminiClient {

    /**
     * Envia la conversacion y entrega cada fragmento de texto al consumidor.
     *
     * @param request   conversacion, instrucciones y herramientas disponibles
     * @param onText    recibe cada fragmento de texto apenas llega
     * @return las partes generadas por el modelo y las herramientas que pidio ejecutar
     */
    GeminiTurn stream(GeminiRequest request, Consumer<String> onText);

    record GeminiRequest(
            String model,
            String systemInstruction,
            List<JsonNode> contents,
            List<JsonNode> functionDeclarations,
            String thinkingLevel,
            int maxOutputTokens
    ) {
    }

    record GeminiTurn(List<JsonNode> modelParts, List<FunctionCall> calls) {

        public boolean hasCalls() {
            return !calls.isEmpty();
        }
    }

    record FunctionCall(String name, JsonNode args) {
    }
}
