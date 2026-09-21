package com.quinvoracode.iecmcr.assignment.dto;

public record AssignmentStatsResponse(
        long totalStudents,
        long submitted,
        long graded,
        long pending,
        long late,
        Double averageScore
) {
}
