package com.quinvoracode.iecmcr.assignment.dto;

import com.quinvoracode.iecmcr.assignment.enums.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record QuizQuestionRequest(
        @NotNull(message = "El orden de la pregunta es obligatorio")
        Integer ordinal,

        @NotBlank(message = "El enunciado es obligatorio")
        String statement,

        @NotNull(message = "El tipo de pregunta es obligatorio")
        QuestionType type,

        @NotNull(message = "El puntaje es obligatorio")
        @DecimalMin(value = "0.1", message = "El puntaje minimo es 0.1")
        BigDecimal score,

        boolean required,

        @Valid
        List<QuizOptionRequest> options
) {
}
