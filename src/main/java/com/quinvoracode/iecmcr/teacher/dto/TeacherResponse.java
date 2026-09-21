package com.quinvoracode.iecmcr.teacher.dto;

import com.quinvoracode.iecmcr.identity.dto.PersonResponse;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;

import java.time.LocalDate;

public record TeacherResponse(
        Long id,
        String teacherCode,
        TeacherStatus status,
        String specialty,
        LocalDate hireDate,
        PersonResponse person,
        long assignedCourses,
        Long userId,
        String username
) {
}
