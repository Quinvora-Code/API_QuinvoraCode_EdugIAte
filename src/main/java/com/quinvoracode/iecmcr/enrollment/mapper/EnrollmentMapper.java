package com.quinvoracode.iecmcr.enrollment.mapper;

import com.quinvoracode.iecmcr.enrollment.dto.EnrollmentResponse;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentMapper {

    public EnrollmentResponse toResponse(Enrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getStudent().getId(),
                enrollment.getStudent().getStudentCode(),
                enrollment.getStudent().getPerson().getListingName(),
                enrollment.getSection().getId(),
                enrollment.getSection().getDisplayName(),
                enrollment.getSection().getGrade().getId(),
                enrollment.getSection().getGrade().getName(),
                enrollment.getAcademicYear().getId(),
                enrollment.getAcademicYear().getYear(),
                enrollment.getEnrollmentDate(),
                enrollment.getStatus(),
                enrollment.getFinalResult());
    }
}
