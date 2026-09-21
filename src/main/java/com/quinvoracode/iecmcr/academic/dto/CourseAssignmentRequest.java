package com.quinvoracode.iecmcr.academic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CourseAssignmentRequest(
        @NotNull(message = "El salon es obligatorio")
        Long sectionId,

        @NotNull(message = "El curso es obligatorio")
        Long courseId,

        @NotNull(message = "El docente es obligatorio")
        Long teacherId,

        @NotNull(message = "Las horas semanales son obligatorias")
        @Min(value = 1, message = "Minimo 1 hora semanal")
        @Max(value = 20, message = "Maximo 20 horas semanales")
        Integer weeklyHours
) {
}
