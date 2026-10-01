package com.quinvoracode.iecmcr.assistant.exception;

/**
 * El asistente no pudo responder por un problema del servicio de IA, no del usuario.
 */
public class AssistantUnavailableException extends RuntimeException {

    public AssistantUnavailableException(String message) {
        super(message);
    }
}
