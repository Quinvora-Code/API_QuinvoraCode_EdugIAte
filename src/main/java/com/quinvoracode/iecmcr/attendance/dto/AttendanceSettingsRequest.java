package com.quinvoracode.iecmcr.attendance.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AttendanceSettingsRequest(
        @NotNull(message = "La tolerancia de tardanza es obligatoria")
        @Min(value = 0, message = "La tolerancia no puede ser negativa")
        @Max(value = 120, message = "La tolerancia maxima es 120 minutos")
        Integer lateToleranceMinutes,

        @NotNull(message = "La ventana de edicion es obligatoria")
        @Min(value = 0, message = "La ventana no puede ser negativa")
        @Max(value = 1440, message = "La ventana maxima es 1440 minutos")
        Integer editWindowMinutes,

        @NotNull(message = "El limite de ediciones posteriores es obligatorio")
        @Min(value = 0, message = "El limite no puede ser negativo")
        @Max(value = 20, message = "El limite maximo es 20")
        Integer postWindowEditLimit,

        @NotNull(message = "Debe indicar si se permiten sesiones retroactivas")
        Boolean allowBackdatedSessions,

        @NotNull(message = "El limite de dias retroactivos es obligatorio")
        @Min(value = 0, message = "El limite no puede ser negativo")
        @Max(value = 30, message = "El limite maximo es 30 dias")
        Integer backdateLimitDays
) {
}
