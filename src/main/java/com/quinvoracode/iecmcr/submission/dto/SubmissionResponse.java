package com.quinvoracode.iecmcr.submission.dto;

import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record SubmissionResponse(
        Long id,
        Long assignmentId,
        String assignmentTitle,
        AssignmentType assignmentType,
        String courseName,
        String sectionName,
        BigDecimal maxScore,
        OffsetDateTime dueDate,
        boolean openForSubmission,
        Long studentId,
        String studentCode,
        String studentName,
        SubmissionStatus status,
        String studentNote,
        OffsetDateTime submittedAt,
        boolean late,
        BigDecimal score,
        String feedback,
        OffsetDateTime gradedAt,
        String gradedByName,
        List<AttachmentResponse> attachments
) {
}
