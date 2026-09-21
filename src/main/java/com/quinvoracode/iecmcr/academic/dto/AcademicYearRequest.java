package com.quinvoracode.iecmcr.academic.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AcademicYearRequest(
        @NotNull(message = "El anio es obligatorio")
        @Min(value = 2000, message = "El anio debe ser posterior al 2000")
        Integer year,

        @Size(max = 60)
        String name,

        @NotNull(message = "La fecha de inicio es obligatoria")
        LocalDate startDate,

        @NotNull(message = "La fecha de fin es obligatoria")
        LocalDate endDate
) {
}
