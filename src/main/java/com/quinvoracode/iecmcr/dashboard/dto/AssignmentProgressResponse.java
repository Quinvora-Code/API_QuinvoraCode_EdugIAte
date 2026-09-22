package com.quinvoracode.iecmcr.dashboard.dto;

public record AssignmentProgressResponse(
        String title,
        String course,
        long submitted,
        long graded,
        long pending
) {
}
