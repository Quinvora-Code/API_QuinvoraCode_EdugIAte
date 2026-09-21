package com.quinvoracode.iecmcr.enrollment.dto;

import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.enums.FinalResult;

import java.time.LocalDate;

public record EnrollmentResponse(
        Long id,
        Long studentId,
        String studentCode,
        String studentName,
        Long sectionId,
        String sectionName,
        Long gradeId,
        String gradeName,
        Long academicYearId,
        Integer year,
        LocalDate enrollmentDate,
        EnrollmentStatus status,
        FinalResult finalResult
) {
}
