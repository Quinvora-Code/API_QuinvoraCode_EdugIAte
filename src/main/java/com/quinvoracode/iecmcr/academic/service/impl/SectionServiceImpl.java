package com.quinvoracode.iecmcr.academic.service.impl;

import com.quinvoracode.iecmcr.academic.dto.SectionRequest;
import com.quinvoracode.iecmcr.academic.dto.SectionResponse;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.Grade;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.GradeRepository;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.academic.service.SectionService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SectionServiceImpl implements SectionService {

    private final SectionRepository sectionRepository;
    private final GradeRepository gradeRepository;
    private final TeacherRepository teacherRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AcademicYearService academicYearService;
    private final AcademicMapper academicMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<SectionResponse> listByAcademicYear(Long academicYearId, boolean onlyActive) {
        return sectionRepository.findByAcademicYear(academicYearId, onlyActive).stream()
                .map(section -> academicMapper.toResponse(section, countEnrolled(section.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SectionResponse> listByActiveYear() {
        return listByAcademicYear(academicYearService.requireActive().getId(), true);
    }

    @Override
    @Transactional(readOnly = true)
    public SectionResponse get(Long sectionId) {
        Section section = require(sectionId);
        return academicMapper.toResponse(section, countEnrolled(sectionId));
    }

    @Override
    @Transactional
    public SectionResponse create(SectionRequest request) {
        AcademicYear year = academicYearService.requireById(request.academicYearId());
        assertYearEditable(year);
        Grade grade = requireGrade(request.gradeId());
        String name = request.name().trim().toUpperCase(Locale.ROOT);

        if (sectionRepository.existsByAcademicYearIdAndGradeIdAndName(year.getId(), grade.getId(), name)) {
            throw new ConflictException("Ya existe el salon " + grade.getName() + " \"" + name + "\" en ese anio");
        }

        Section section = Section.builder()
                .academicYear(year)
                .grade(grade)
                .name(name)
                .capacity(request.capacity())
                .room(request.room())
                .floor(request.floor())
                .shift(request.shift())
                .tutorTeacher(resolveTutor(request.tutorTeacherId()))
                .active(true)
                .build();
        sectionRepository.save(section);

        auditService.record("SECTION_CREATED", "Section", section.getId(),
                "Se creo el salon " + section.getDisplayName());
        return academicMapper.toResponse(section, 0L);
    }

    @Override
    @Transactional
    public SectionResponse update(Long sectionId, SectionRequest request) {
        Section section = require(sectionId);
        assertYearEditable(section.getAcademicYear());
        Grade grade = requireGrade(request.gradeId());
        String name = request.name().trim().toUpperCase(Locale.ROOT);

        boolean sameKey = section.getGrade().getId().equals(grade.getId()) && section.getName().equals(name);
        if (!sameKey && sectionRepository.existsByAcademicYearIdAndGradeIdAndName(
                section.getAcademicYear().getId(), grade.getId(), name)) {
            throw new ConflictException("Ya existe el salon " + grade.getName() + " \"" + name + "\" en ese anio");
        }

        long enrolled = countEnrolled(sectionId);
        if (request.capacity() < enrolled) {
            throw new BusinessException("La capacidad no puede ser menor a los " + enrolled + " alumnos matriculados");
        }

        section.setGrade(grade);
        section.setName(name);
        section.setCapacity(request.capacity());
        section.setRoom(request.room());
        section.setFloor(request.floor());
        section.setShift(request.shift());
        section.setTutorTeacher(resolveTutor(request.tutorTeacherId()));

        auditService.record("SECTION_UPDATED", "Section", sectionId,
                "Se actualizo el salon " + section.getDisplayName());
        return academicMapper.toResponse(section, enrolled);
    }

    @Override
    @Transactional
    public SectionResponse changeStatus(Long sectionId, boolean active) {
        Section section = require(sectionId);
        long enrolled = countEnrolled(sectionId);
        if (!active && enrolled > 0) {
            throw new BusinessException("No se puede desactivar un salon con alumnos matriculados");
        }
        section.setActive(active);
        auditService.record("SECTION_STATUS_CHANGED", "Section", sectionId, "Activo: " + active);
        return academicMapper.toResponse(section, enrolled);
    }

    @Override
    @Transactional(readOnly = true)
    public Section require(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Salon", sectionId));
    }

    private long countEnrolled(Long sectionId) {
        return enrollmentRepository.countBySectionIdAndStatus(sectionId, EnrollmentStatus.ACTIVE);
    }

    private Grade requireGrade(Long gradeId) {
        return gradeRepository.findById(gradeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Grado", gradeId));
    }

    private Teacher resolveTutor(Long tutorTeacherId) {
        if (tutorTeacherId == null) {
            return null;
        }
        return teacherRepository.findById(tutorTeacherId)
                .orElseThrow(() -> ResourceNotFoundException.of("Docente", tutorTeacherId));
    }

    private void assertYearEditable(AcademicYear year) {
        if (year.getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessException("El anio academico " + year.getYear() + " esta cerrado");
        }
    }
}
