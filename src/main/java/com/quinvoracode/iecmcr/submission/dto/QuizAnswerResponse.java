package com.quinvoracode.iecmcr.submission.dto;

import java.math.BigDecimal;
import java.util.List;

public record QuizAnswerResponse(
        Long id,
        Long questionId,
        String statement,
        String answerText,
        List<Long> selectedOptionIds,
        BigDecimal scoreAwarded,
        BigDecimal questionScore
) {
}
