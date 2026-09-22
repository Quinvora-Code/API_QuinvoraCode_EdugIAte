package com.quinvoracode.iecmcr.dashboard.dto;

public record SubmissionOverviewResponse(
        long total,
        long delivered,
        long graded,
        double deliveryRate,
        double gradedRate
) {
}
