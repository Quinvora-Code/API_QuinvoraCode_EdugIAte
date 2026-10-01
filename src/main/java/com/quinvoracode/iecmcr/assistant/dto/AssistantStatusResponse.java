package com.quinvoracode.iecmcr.assistant.dto;

/**
 * Lo que el frontend necesita saber para mostrar (o no) el asistente.
 */
public record AssistantStatusResponse(
        boolean disponible,
        String motivo,
        String rol,
        boolean puedeProponer,
        boolean puedeConfirmar,
        boolean puedeConsultarDatos,
        boolean puedeAnuncios,
        boolean puedeTrabajos,
        String alcanceDatos
) {
}
