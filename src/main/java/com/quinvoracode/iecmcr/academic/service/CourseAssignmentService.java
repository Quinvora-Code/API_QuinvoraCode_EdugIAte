package com.quinvoracode.iecmcr.academic.service;

import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;

import java.util.List;

public interface CourseAssignmentService {

    List<CourseAssignmentResponse> listBySection(Long sectionId);

    List<CourseAssignmentResponse> listByTeacher(Long teacherId, Long academicYearId);

    List<CourseAssignmentResponse> listForCurrentTeacher();

    List<CourseAssignmentResponse> listForCurrentStudent();

    CourseAssignmentResponse get(Long courseAssignmentId);

    CourseAssignmentResponse create(CourseAssignmentRequest request);

    CourseAssignmentResponse update(Long courseAssignmentId, CourseAssignmentRequest request);

    void delete(Long courseAssignmentId);

    CourseAssignment require(Long courseAssignmentId);

    CourseAssignment requireOwnedByTeacher(Long courseAssignmentId, Long teacherId);
}
