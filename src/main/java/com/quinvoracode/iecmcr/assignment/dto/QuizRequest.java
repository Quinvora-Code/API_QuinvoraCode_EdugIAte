package com.quinvoracode.iecmcr.assignment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record QuizRequest(
        @Min(value = 1, message = "El tiempo limite minimo es 1 minuto")
        @Max(value = 480, message = "El tiempo limite maximo es 480 minutos")
        Integer timeLimitMinutes,

        @NotNull(message = "La cantidad de intentos es obligatoria")
        @Min(value = 1, message = "Debe permitir al menos un intento")
        @Max(value = 10, message = "Maximo 10 intentos")
        Integer attemptsAllowed,

        boolean shuffleQuestions,

        boolean shuffleOptions,

        boolean showResultsImmediately,

        @NotEmpty(message = "El cuestionario debe tener al menos una pregunta")
        @Valid
        List<QuizQuestionRequest> questions
) {
}
