package com.quinvoracode.iecmcr.academic.service.impl;

import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.entity.Course;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.academic.repository.CourseRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.academic.service.SectionService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class CourseAssignmentServiceImpl implements CourseAssignmentService {

    private final CourseAssignmentRepository courseAssignmentRepository;
    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final SectionService sectionService;
    private final AcademicYearService academicYearService;
    private final AcademicMapper academicMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssignmentResponse> listBySection(Long sectionId) {
        return courseAssignmentRepository.findActiveBySectionId(sectionId).stream()
                .map(academicMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssignmentResponse> listByTeacher(Long teacherId, Long academicYearId) {
        Long yearId = academicYearId == null ? academicYearService.requireActive().getId() : academicYearId;
        return courseAssignmentRepository.findActiveByTeacherAndYear(teacherId, yearId).stream()
                .map(academicMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssignmentResponse> listForCurrentTeacher() {
        return listByTeacher(SecurityUtils.currentTeacherId(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAssignmentResponse> listForCurrentStudent() {
        Enrollment enrollment = enrollmentRepository
                .findActiveEnrollment(SecurityUtils.currentStudentId(), EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException("El alumno no cuenta con una matricula activa"));
        return listBySection(enrollment.getSection().getId());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssignmentResponse get(Long courseAssignmentId) {
        return academicMapper.toResponse(require(courseAssignmentId));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.ANNOUNCEMENT_AUDIENCE, CacheConfig.SECTION_SCHEDULE}, allEntries = true)
    public CourseAssignmentResponse create(CourseAssignmentRequest request) {
        Section section = sectionService.require(request.sectionId());
        Course course = requireCourse(request.courseId());
        Teacher teacher = requireTeacher(request.teacherId());

        if (courseAssignmentRepository.existsBySectionIdAndCourseId(section.getId(), course.getId())) {
            throw new ConflictException("El curso ya esta asignado a ese salon");
        }

        CourseAssignment assignment = CourseAssignment.builder()
                .section(section)
                .course(course)
                .teacher(teacher)
                .weeklyHours(request.weeklyHours())
                .active(true)
                .build();
        courseAssignmentRepository.save(assignment);

        auditService.record("COURSE_ASSIGNMENT_CREATED", "CourseAssignment", assignment.getId(),
                "Se asigno %s a %s con el docente %s".formatted(
                        course.getName(), section.getDisplayName(), teacher.getPerson().getFullName()));
        return academicMapper.toResponse(assignment);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.ANNOUNCEMENT_AUDIENCE, CacheConfig.SECTION_SCHEDULE}, allEntries = true)
    public CourseAssignmentResponse update(Long courseAssignmentId, CourseAssignmentRequest request) {
        CourseAssignment assignment = require(courseAssignmentId);
        Section section = sectionService.require(request.sectionId());
        Course course = requireCourse(request.courseId());
        Teacher teacher = requireTeacher(request.teacherId());

        if (courseAssignmentRepository.existsBySectionIdAndCourseIdAndIdNot(
                section.getId(), course.getId(), courseAssignmentId)) {
            throw new ConflictException("El curso ya esta asignado a ese salon");
        }

        assignment.setSection(section);
        assignment.setCourse(course);
        assignment.setTeacher(teacher);
        assignment.setWeeklyHours(request.weeklyHours());

        auditService.record("COURSE_ASSIGNMENT_UPDATED", "CourseAssignment", courseAssignmentId,
                "Se actualizo la asignacion de " + course.getName());
        return academicMapper.toResponse(assignment);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.ANNOUNCEMENT_AUDIENCE, CacheConfig.SECTION_SCHEDULE}, allEntries = true)
    public void delete(Long courseAssignmentId) {
        CourseAssignment assignment = require(courseAssignmentId);
        scheduleSlotRepository.deactivateByCourseAssignmentId(courseAssignmentId);
        assignment.setActive(false);
        auditService.record("COURSE_ASSIGNMENT_DISABLED", "CourseAssignment", courseAssignmentId,
                "Se deshabilito la asignacion de " + assignment.getCourse().getName());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssignment require(Long courseAssignmentId) {
        return courseAssignmentRepository.findDetailedById(courseAssignmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Asignacion de curso", courseAssignmentId));
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssignment requireOwnedByTeacher(Long courseAssignmentId, Long teacherId) {
        CourseAssignment assignment = require(courseAssignmentId);
        if (!assignment.getTeacher().getId().equals(teacherId)) {
            throw new AccessDeniedOperationException("El curso no pertenece al docente autenticado");
        }
        return assignment;
    }

    private Course requireCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> ResourceNotFoundException.of("Curso", courseId));
        if (!course.isActive()) {
            throw new BusinessException("El curso " + course.getName() + " esta inactivo");
        }
        return course;
    }

    private Teacher requireTeacher(Long teacherId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> ResourceNotFoundException.of("Docente", teacherId));
        if (teacher.getStatus() != TeacherStatus.ACTIVE) {
            throw new BusinessException("El docente " + teacher.getPerson().getFullName() + " esta inactivo");
        }
        return teacher;
    }
}
