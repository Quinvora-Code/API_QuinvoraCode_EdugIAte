package com.quinvoracode.iecmcr.academic.dto;

import java.time.LocalDate;

public record AcademicPeriodResponse(
        Long id,
        Long academicYearId,
        String name,
        Integer ordinal,
        LocalDate startDate,
        LocalDate endDate,
        boolean current
) {
}
