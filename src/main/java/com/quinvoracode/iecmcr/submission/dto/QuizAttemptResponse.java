package com.quinvoracode.iecmcr.submission.dto;

import com.quinvoracode.iecmcr.submission.enums.AttemptStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record QuizAttemptResponse(
        Long id,
        Long quizId,
        Long assignmentId,
        Long submissionId,
        Integer attemptNumber,
        Integer attemptsAllowed,
        Integer timeLimitMinutes,
        AttemptStatus status,
        OffsetDateTime startedAt,
        OffsetDateTime expiresAt,
        OffsetDateTime submittedAt,
        BigDecimal score,
        BigDecimal totalScore,
        boolean requiresManualReview,
        List<QuizAnswerResponse> answers
) {
}
