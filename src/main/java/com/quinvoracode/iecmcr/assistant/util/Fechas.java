package com.quinvoracode.iecmcr.assistant.util;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * Interpreta las fechas que escribe el modelo. Si no traen zona horaria se asumen en la del colegio.
 */
@Component
@RequiredArgsConstructor
public class Fechas {

    private final AppProperties appProperties;

    public ZoneId zona() {
        return ZoneId.of(appProperties.timezone());
    }

    public OffsetDateTime parsear(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String texto = valor.trim();
        try {
            return OffsetDateTime.parse(texto);
        } catch (DateTimeParseException ignored) {
            // se intenta sin zona horaria
        }
        try {
            return LocalDateTime.parse(texto).atZone(zona()).toOffsetDateTime();
        } catch (DateTimeParseException ignored) {
            // se intenta solo con la fecha
        }
        try {
            return LocalDate.parse(texto).atStartOfDay(zona()).toOffsetDateTime();
        } catch (DateTimeParseException e) {
            throw new BusinessException("No entendi la fecha '" + valor + "'");
        }
    }

    /** Igual que {@link #parsear}, pero exige que la fecha sea futura. */
    public OffsetDateTime futuro(String valor) {
        OffsetDateTime fecha = parsear(valor);
        if (fecha == null) {
            return null;
        }
        if (fecha.isBefore(OffsetDateTime.now())) {
            throw new BusinessException("La fecha de programacion ya paso");
        }
        return fecha;
    }
}
