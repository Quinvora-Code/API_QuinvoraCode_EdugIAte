package com.quinvoracode.iecmcr.student.dto;

import com.quinvoracode.iecmcr.identity.dto.PersonResponse;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;

import java.time.LocalDate;

public record StudentResponse(
        Long id,
        String studentCode,
        StudentStatus status,
        LocalDate admissionDate,
        PersonResponse person,
        String guardianName,
        String guardianPhone,
        String guardianEmail,
        String guardianRelationship,
        String observations,
        Long sectionId,
        String sectionName,
        Long gradeId,
        String gradeName,
        Integer academicYear,
        Long userId,
        String username
) {
}
