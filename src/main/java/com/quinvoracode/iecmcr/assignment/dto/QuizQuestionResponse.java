package com.quinvoracode.iecmcr.assignment.dto;

import com.quinvoracode.iecmcr.assignment.enums.QuestionType;

import java.math.BigDecimal;
import java.util.List;

public record QuizQuestionResponse(
        Long id,
        Integer ordinal,
        String statement,
        QuestionType type,
        BigDecimal score,
        boolean required,
        List<QuizOptionResponse> options
) {
}
