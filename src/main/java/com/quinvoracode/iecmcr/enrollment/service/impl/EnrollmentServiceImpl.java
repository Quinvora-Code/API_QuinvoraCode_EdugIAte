package com.quinvoracode.iecmcr.enrollment.service.impl;

import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.enrollment.dto.EnrollmentResponse;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.mapper.EnrollmentMapper;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SectionRepository sectionRepository;
    private final EnrollmentMapper enrollmentMapper;
    private final AuditService auditService;

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public EnrollmentResponse enroll(Long studentId, Long sectionId) {
        Student student = requireStudent(studentId);
        Section section = requireSection(sectionId);
        assertSectionUsable(section);

        Long academicYearId = section.getAcademicYear().getId();
        if (enrollmentRepository.existsByStudentIdAndAcademicYearId(studentId, academicYearId)) {
            throw new BusinessException("El alumno ya cuenta con una matricula en el anio "
                    + section.getAcademicYear().getYear());
        }
        assertCapacity(section);

        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .section(section)
                .academicYear(section.getAcademicYear())
                .enrollmentDate(LocalDate.now())
                .status(EnrollmentStatus.ACTIVE)
                .build();
        enrollmentRepository.save(enrollment);

        auditService.record("ENROLLMENT_CREATED", "Enrollment", enrollment.getId(),
                "Matricula de %s en %s".formatted(student.getPerson().getFullName(), section.getDisplayName()));
        return enrollmentMapper.toResponse(enrollment);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public EnrollmentResponse transfer(Long studentId, Long sectionId) {
        Section section = requireSection(sectionId);
        assertSectionUsable(section);

        Enrollment enrollment = enrollmentRepository
                .findByStudentIdAndAcademicYearId(studentId, section.getAcademicYear().getId())
                .orElse(null);

        if (enrollment == null) {
            return enroll(studentId, sectionId);
        }
        if (enrollment.getSection().getId().equals(sectionId)) {
            return enrollmentMapper.toResponse(enrollment);
        }
        assertCapacity(section);

        String previous = enrollment.getSection().getDisplayName();
        enrollment.setSection(section);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);

        auditService.record("ENROLLMENT_TRANSFERRED", "Enrollment", enrollment.getId(),
                "Traslado de %s a %s".formatted(previous, section.getDisplayName()));
        return enrollmentMapper.toResponse(enrollment);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public void closeActiveEnrollment(Long studentId, EnrollmentStatus status) {
        enrollmentRepository.findActiveEnrollment(studentId, EnrollmentStatus.ACTIVE)
                .ifPresent(enrollment -> enrollment.setStatus(status));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listBySection(Long sectionId) {
        return enrollmentRepository.findBySectionAndStatus(sectionId, EnrollmentStatus.ACTIVE).stream()
                .map(enrollmentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> history(Long studentId) {
        return enrollmentRepository.findHistoryByStudent(studentId).stream()
                .map(enrollmentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Enrollment requireActiveEnrollment(Long studentId) {
        return enrollmentRepository.findActiveEnrollment(studentId, EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException("El alumno no cuenta con una matricula activa"));
    }

    @Override
    @Transactional(readOnly = true)
    public Enrollment requireActiveEnrollmentForCurrentStudent() {
        return requireActiveEnrollment(SecurityUtils.currentStudentId());
    }

    private Student requireStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Alumno", studentId));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new BusinessException("El alumno no se encuentra activo");
        }
        return student;
    }

    private Section requireSection(Long sectionId) {
        return sectionRepository.lockById(sectionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Salon", sectionId));
    }

    private void assertSectionUsable(Section section) {
        if (!section.isActive()) {
            throw new BusinessException("El salon " + section.getDisplayName() + " esta inactivo");
        }
        if (section.getAcademicYear().getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessException("El anio academico " + section.getAcademicYear().getYear() + " esta cerrado");
        }
    }

    private void assertCapacity(Section section) {
        long enrolled = enrollmentRepository.countBySectionIdAndStatus(section.getId(), EnrollmentStatus.ACTIVE);
        if (enrolled >= section.getCapacity()) {
            throw new BusinessException("El salon " + section.getDisplayName() + " alcanzo su capacidad maxima");
        }
    }
}
