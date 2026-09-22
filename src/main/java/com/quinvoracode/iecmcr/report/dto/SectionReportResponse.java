package com.quinvoracode.iecmcr.report.dto;

import com.quinvoracode.iecmcr.dashboard.dto.ChartPoint;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;

import java.util.List;

public record SectionReportResponse(
        Long sectionId,
        String sectionName,
        String tutorName,
        int studentCount,
        Double attendanceRate,
        Double averageScore,
        Double deliveryRate,
        long atRiskCount,
        long watchCount,
        long totalAbsences,
        long totalLates,
        List<ChartPoint> courseAverages,
        List<ChartPoint> gradeBands,
        List<ChartPoint> riskDistribution,
        List<StudentPerformanceResponse> students
) {
}
