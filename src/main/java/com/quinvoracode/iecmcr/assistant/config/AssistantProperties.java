package com.quinvoracode.iecmcr.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracion del asistente de IA del portal.
 */
@ConfigurationProperties(prefix = "app.assistant")
public record AssistantProperties(
        boolean enabled,
        String apiKey,
        String modelFast,
        String modelDeep,
        int maxOutputTokens,
        int requestTimeoutSeconds,
        int historyMessages,
        int maxSqlRows,
        int sqlTimeoutMs,
        int actionTtlHours,
        int maxToolRounds
) {

    public boolean configured() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    public String model(boolean deep) {
        return deep ? modelDeep : modelFast;
    }

    /** Gemini 3 usa niveles de pensamiento; el modo rapido prioriza la latencia. */
    public String thinkingLevel(boolean deep) {
        return deep ? "LOW" : "MINIMAL";
    }
}
