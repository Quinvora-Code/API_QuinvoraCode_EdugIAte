package com.quinvoracode.iecmcr.enrollment.dto;

public record PromotionCandidateResponse(
        Long studentId,
        String studentCode,
        String fullName,
        Long enrollmentId,
        Double attendanceRate,
        Double averageScore
) {
}
