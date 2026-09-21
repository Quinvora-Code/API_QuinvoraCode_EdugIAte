package com.quinvoracode.iecmcr.academic.dto;

public record CourseAssignmentResponse(
        Long id,
        Long sectionId,
        String sectionName,
        Long gradeId,
        String gradeName,
        Long courseId,
        String courseCode,
        String courseName,
        String courseArea,
        Long teacherId,
        String teacherName,
        Integer weeklyHours,
        boolean active
) {
}
