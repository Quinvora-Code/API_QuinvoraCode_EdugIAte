package com.quinvoracode.iecmcr.assignment.dto;

import java.math.BigDecimal;
import java.util.List;

public record QuizResponse(
        Long id,
        Long assignmentId,
        Integer timeLimitMinutes,
        Integer attemptsAllowed,
        boolean shuffleQuestions,
        boolean shuffleOptions,
        boolean showResultsImmediately,
        BigDecimal totalScore,
        List<QuizQuestionResponse> questions
) {
}
