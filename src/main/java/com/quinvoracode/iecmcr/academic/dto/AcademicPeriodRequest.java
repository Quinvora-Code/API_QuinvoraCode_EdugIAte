package com.quinvoracode.iecmcr.academic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AcademicPeriodRequest(
        @NotBlank(message = "El nombre del periodo es obligatorio")
        String name,

        @NotNull(message = "El orden del periodo es obligatorio")
        @Min(value = 1, message = "El orden minimo es 1")
        @Max(value = 8, message = "El orden maximo es 8")
        Integer ordinal,

        @NotNull(message = "La fecha de inicio es obligatoria")
        LocalDate startDate,

        @NotNull(message = "La fecha de fin es obligatoria")
        LocalDate endDate
) {
}
