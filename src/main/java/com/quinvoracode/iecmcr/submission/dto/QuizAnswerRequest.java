package com.quinvoracode.iecmcr.submission.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record QuizAnswerRequest(
        @NotNull(message = "La pregunta es obligatoria")
        Long questionId,

        String answerText,

        List<Long> selectedOptionIds
) {
}
