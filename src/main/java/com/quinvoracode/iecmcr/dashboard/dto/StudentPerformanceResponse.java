package com.quinvoracode.iecmcr.dashboard.dto;

import java.util.List;

public record StudentPerformanceResponse(
        Long studentId,
        String code,
        String name,
        String section,
        long present,
        long late,
        long absent,
        long justified,
        long totalSessions,
        Double attendanceRate,
        Double averageScore,
        long gradedCount,
        long delivered,
        long assigned,
        Double deliveryRate,
        RiskLevel riskLevel,
        List<String> reasons
) {
}
