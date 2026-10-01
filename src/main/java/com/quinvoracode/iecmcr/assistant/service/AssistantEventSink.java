package com.quinvoracode.iecmcr.assistant.service;

/**
 * Canal por el que el asistente envia eventos al navegador mientras responde.
 */
@FunctionalInterface
public interface AssistantEventSink {

    void emit(String tipo, Object valor);
}
