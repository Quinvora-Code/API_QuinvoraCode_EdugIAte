package com.quinvoracode.iecmcr.assistant.dto;

import com.quinvoracode.iecmcr.assistant.enums.AssistantActionStatus;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionType;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Accion propuesta por el asistente, tal como la ve el usuario antes de confirmarla.
 */
public record AssistantActionResponse(
        Long id,
        AssistantActionType tipo,
        String resumen,
        Map<String, Object> detalle,
        AssistantActionStatus estado,
        Long entidadCreada,
        String error,
        OffsetDateTime creadoEn
) {
}
