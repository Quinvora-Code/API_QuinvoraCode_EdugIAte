package com.quinvoracode.iecmcr.assignment.dto;

import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record AssignmentResponse(
        Long id,
        Long courseAssignmentId,
        Long courseId,
        String courseName,
        Long sectionId,
        String sectionName,
        String gradeName,
        Long teacherId,
        String teacherName,
        Long academicPeriodId,
        String academicPeriodName,
        String title,
        String description,
        AssignmentType type,
        BigDecimal maxScore,
        OffsetDateTime startDate,
        OffsetDateTime dueDate,
        boolean allowLate,
        BigDecimal latePenaltyPercent,
        AssignmentStatus status,
        OffsetDateTime publishedAt,
        boolean openForSubmission,
        boolean hasQuiz,
        List<AttachmentResponse> attachments,
        AssignmentStatsResponse stats
) {
}
