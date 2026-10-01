package com.quinvoracode.iecmcr.assistant.dto;

import java.math.BigDecimal;

/**
 * Trabajo propuesto por el asistente. Se guarda hasta que el docente confirma.
 */
public record AssignmentProposal(
        Long cursoAsignacionId,
        String titulo,
        String descripcion,
        String tipo,
        BigDecimal puntajeMaximo,
        String fechaInicio,
        String fechaEntrega,
        boolean permitirTarde,
        String programarPara
) {
}
