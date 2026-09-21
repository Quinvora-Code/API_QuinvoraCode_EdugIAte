package com.quinvoracode.iecmcr.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QuizOptionRequest(
        @NotNull(message = "El orden de la alternativa es obligatorio")
        Integer ordinal,

        @NotBlank(message = "El texto de la alternativa es obligatorio")
        @Size(max = 500)
        String text,

        boolean correct
) {
}
