package com.quinvoracode.iecmcr.academic.dto;

import com.quinvoracode.iecmcr.academic.enums.EducationLevel;

public record GradeResponse(
        Long id,
        String code,
        String name,
        EducationLevel level,
        Integer ordinal,
        boolean active
) {
}
