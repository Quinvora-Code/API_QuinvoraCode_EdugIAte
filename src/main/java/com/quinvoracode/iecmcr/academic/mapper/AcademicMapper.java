package com.quinvoracode.iecmcr.academic.mapper;

import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodResponse;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearResponse;
import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.dto.CourseResponse;
import com.quinvoracode.iecmcr.academic.dto.GradeResponse;
import com.quinvoracode.iecmcr.academic.dto.SectionResponse;
import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.Course;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Grade;
import com.quinvoracode.iecmcr.academic.entity.Section;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class AcademicMapper {

    public AcademicYearResponse toResponse(AcademicYear year, List<AcademicPeriod> periods) {
        return new AcademicYearResponse(
                year.getId(),
                year.getYear(),
                year.getName(),
                year.getStartDate(),
                year.getEndDate(),
                year.getStatus(),
                periods == null ? List.of() : periods.stream().map(this::toResponse).toList());
    }

    public AcademicPeriodResponse toResponse(AcademicPeriod period) {
        LocalDate today = LocalDate.now();
        boolean current = !today.isBefore(period.getStartDate()) && !today.isAfter(period.getEndDate());
        return new AcademicPeriodResponse(
                period.getId(),
                period.getAcademicYear().getId(),
                period.getName(),
                period.getOrdinal(),
                period.getStartDate(),
                period.getEndDate(),
                current);
    }

    public GradeResponse toResponse(Grade grade) {
        return new GradeResponse(
                grade.getId(),
                grade.getCode(),
                grade.getName(),
                grade.getLevel(),
                grade.getOrdinal(),
                grade.isActive());
    }

    public CourseResponse toResponse(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getCode(),
                course.getName(),
                course.getDescription(),
                course.getArea(),
                course.isActive());
    }

    public SectionResponse toResponse(Section section, long enrolledCount) {
        return new SectionResponse(
                section.getId(),
                section.getAcademicYear().getId(),
                section.getAcademicYear().getYear(),
                section.getGrade().getId(),
                section.getGrade().getName(),
                section.getGrade().getOrdinal(),
                section.getName(),
                section.getDisplayName(),
                section.getCapacity(),
                enrolledCount,
                section.getRoom(),
                section.getFloor(),
                section.getShift(),
                section.getTutorTeacher() == null ? null : section.getTutorTeacher().getId(),
                section.getTutorTeacher() == null ? null : section.getTutorTeacher().getPerson().getFullName(),
                section.isActive());
    }

    public CourseAssignmentResponse toResponse(CourseAssignment assignment) {
        Section section = assignment.getSection();
        return new CourseAssignmentResponse(
                assignment.getId(),
                section.getId(),
                section.getDisplayName(),
                section.getGrade().getId(),
                section.getGrade().getName(),
                assignment.getCourse().getId(),
                assignment.getCourse().getCode(),
                assignment.getCourse().getName(),
                assignment.getCourse().getArea(),
                assignment.getTeacher().getId(),
                assignment.getTeacher().getPerson().getFullName(),
                assignment.getWeeklyHours(),
                assignment.isActive());
    }
}
