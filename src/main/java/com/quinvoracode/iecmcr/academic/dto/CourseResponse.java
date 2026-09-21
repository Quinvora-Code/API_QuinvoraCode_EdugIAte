package com.quinvoracode.iecmcr.academic.dto;

public record CourseResponse(
        Long id,
        String code,
        String name,
        String description,
        String area,
        boolean active
) {
}
