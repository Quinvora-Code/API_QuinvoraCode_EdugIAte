package com.quinvoracode.iecmcr.academic.service.impl;

import com.quinvoracode.iecmcr.academic.dto.CourseRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseResponse;
import com.quinvoracode.iecmcr.academic.entity.Course;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.CourseRepository;
import com.quinvoracode.iecmcr.academic.service.CourseService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final AcademicMapper academicMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> search(String search, Boolean active, Pageable pageable) {
        String pattern = search == null || search.isBlank()
                ? "%"
                : "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
        return PageResponse.from(courseRepository.search(pattern, active, pageable), academicMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseResponse> listActive() {
        return courseRepository.findByActiveTrueOrderByNameAsc().stream().map(academicMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse get(Long courseId) {
        return academicMapper.toResponse(require(courseId));
    }

    @Override
    @Transactional
    public CourseResponse create(CourseRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (courseRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Ya existe un curso con el codigo " + code);
        }
        Course course = Course.builder()
                .code(code)
                .name(request.name().trim())
                .description(request.description())
                .area(request.area())
                .active(true)
                .build();
        courseRepository.save(course);
        auditService.record("COURSE_CREATED", "Course", course.getId(), "Se creo el curso " + course.getName());
        return academicMapper.toResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse update(Long courseId, CourseRequest request) {
        Course course = require(courseId);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (courseRepository.existsByCodeIgnoreCaseAndIdNot(code, courseId)) {
            throw new ConflictException("Ya existe un curso con el codigo " + code);
        }
        course.setCode(code);
        course.setName(request.name().trim());
        course.setDescription(request.description());
        course.setArea(request.area());
        auditService.record("COURSE_UPDATED", "Course", courseId, "Se actualizo el curso " + course.getName());
        return academicMapper.toResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse changeStatus(Long courseId, boolean active) {
        Course course = require(courseId);
        course.setActive(active);
        auditService.record("COURSE_STATUS_CHANGED", "Course", courseId, "Activo: " + active);
        return academicMapper.toResponse(course);
    }

    private Course require(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> ResourceNotFoundException.of("Curso", courseId));
    }
}
