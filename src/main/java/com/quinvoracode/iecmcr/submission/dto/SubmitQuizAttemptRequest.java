package com.quinvoracode.iecmcr.submission.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SubmitQuizAttemptRequest(
        @NotEmpty(message = "Debe responder al menos una pregunta")
        @Valid
        List<QuizAnswerRequest> answers
) {
}
