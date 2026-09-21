package com.quinvoracode.iecmcr.academic.dto;

import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;

import java.time.LocalDate;
import java.util.List;

public record AcademicYearResponse(
        Long id,
        Integer year,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        AcademicYearStatus status,
        List<AcademicPeriodResponse> periods
) {
}
