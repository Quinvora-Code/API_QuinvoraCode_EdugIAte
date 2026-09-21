package com.quinvoracode.iecmcr.enrollment.service;

import com.quinvoracode.iecmcr.enrollment.dto.EnrollmentResponse;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;

import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse enroll(Long studentId, Long sectionId);

    EnrollmentResponse transfer(Long studentId, Long sectionId);

    void closeActiveEnrollment(Long studentId, EnrollmentStatus status);

    List<EnrollmentResponse> listBySection(Long sectionId);

    List<EnrollmentResponse> history(Long studentId);

    Enrollment requireActiveEnrollment(Long studentId);

    Enrollment requireActiveEnrollmentForCurrentStudent();
}
