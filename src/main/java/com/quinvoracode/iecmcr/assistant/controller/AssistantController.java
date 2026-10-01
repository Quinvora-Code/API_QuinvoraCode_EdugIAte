package com.quinvoracode.iecmcr.assistant.controller;

import tools.jackson.databind.ObjectMapper;
import com.quinvoracode.iecmcr.assistant.dto.AssistantActionResponse;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest;
import com.quinvoracode.iecmcr.assistant.dto.AssistantStatusResponse;
import com.quinvoracode.iecmcr.assistant.service.AssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Asistente de IA del portal. La respuesta se transmite en NDJSON para mostrarla mientras se escribe.
 */
@Slf4j
@Tag(name = "Asistente IA")
@RestController
@RequestMapping("/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private static final String NDJSON = "application/x-ndjson";

    private final AssistantService assistantService;
    private final ObjectMapper objectMapper;

    @Operation(summary = "Disponibilidad y permisos del asistente para el usuario actual")
    @GetMapping("/estado")
    public ResponseEntity<AssistantStatusResponse> estado() {
        return ResponseEntity.ok(assistantService.status());
    }

    @Operation(summary = "Conversa con el asistente; la respuesta llega en fragmentos")
    @PostMapping(value = "/chat", produces = NDJSON)
    @PreAuthorize("@access.canView('AI_ASSISTANT')")
    public ResponseEntity<StreamingResponseBody> chat(@Valid @RequestBody AssistantChatRequest request) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();

        StreamingResponseBody cuerpo = salida -> {
            SecurityContext anterior = SecurityContextHolder.getContext();
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(autenticacion);
            SecurityContextHolder.setContext(contexto);
            try {
                assistantService.chat(request, (tipo, valor) -> escribir(salida, tipo, valor));
            } catch (UncheckedIOException e) {
                log.debug("El navegador corto la conexion con el asistente");
            } catch (RuntimeException e) {
                log.warn("Error en el chat del asistente: {}", e.getMessage());
                escribirSeguro(salida, "error", "No pude completar la respuesta. Intenta de nuevo.");
            } finally {
                SecurityContextHolder.setContext(anterior);
            }
        };

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(NDJSON))
                .header("Cache-Control", "no-cache")
                .header("X-Accel-Buffering", "no")
                .body(cuerpo);
    }

    @Operation(summary = "Acciones propuestas por el asistente que esperan confirmacion")
    @GetMapping("/acciones")
    @PreAuthorize("@access.canView('AI_ASSISTANT')")
    public ResponseEntity<List<AssistantActionResponse>> acciones() {
        return ResponseEntity.ok(assistantService.pendingActions());
    }

    @Operation(summary = "Confirma y ejecuta una accion propuesta")
    @PostMapping("/acciones/{actionId}/confirmar")
    @PreAuthorize("@access.canUpdate('AI_ASSISTANT')")
    public ResponseEntity<AssistantActionResponse> confirmar(@PathVariable Long actionId) {
        return ResponseEntity.ok(assistantService.confirm(actionId));
    }

    @Operation(summary = "Descarta una accion propuesta")
    @PostMapping("/acciones/{actionId}/descartar")
    @PreAuthorize("@access.canView('AI_ASSISTANT')")
    public ResponseEntity<AssistantActionResponse> descartar(@PathVariable Long actionId) {
        return ResponseEntity.ok(assistantService.discard(actionId));
    }

    private void escribir(OutputStream salida, String tipo, Object valor) {
        try {
            salida.write(objectMapper.writeValueAsBytes(Map.of("t", tipo, "v", valor)));
            salida.write('\n');
            salida.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void escribirSeguro(OutputStream salida, String tipo, String mensaje) {
        try {
            salida.write(("{\"t\":\"" + tipo + "\",\"v\":\"" + mensaje + "\"}\n").getBytes(StandardCharsets.UTF_8));
            salida.flush();
        } catch (IOException ignored) {
            // la conexion ya se cerro
        }
    }
}
