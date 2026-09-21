package com.quinvoracode.iecmcr.academic.dto;

import com.quinvoracode.iecmcr.academic.enums.Shift;

public record SectionResponse(
        Long id,
        Long academicYearId,
        Integer year,
        Long gradeId,
        String gradeName,
        Integer gradeOrdinal,
        String name,
        String displayName,
        Integer capacity,
        long enrolledCount,
        String room,
        String floor,
        Shift shift,
        Long tutorTeacherId,
        String tutorName,
        boolean active
) {
}
