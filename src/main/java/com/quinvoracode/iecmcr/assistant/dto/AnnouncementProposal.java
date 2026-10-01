package com.quinvoracode.iecmcr.assistant.dto;

/**
 * Anuncio propuesto por el asistente. Se guarda hasta que el usuario confirma.
 */
public record AnnouncementProposal(
        String titulo,
        String contenido,
        String audiencia,
        String prioridad,
        boolean fijado,
        boolean publicarAhora,
        String programarPara,
        String expiraEl
) {
}
