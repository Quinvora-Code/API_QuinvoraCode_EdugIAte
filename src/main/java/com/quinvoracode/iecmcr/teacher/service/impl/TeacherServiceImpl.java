package com.quinvoracode.iecmcr.teacher.service.impl;

import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.auth.repository.RefreshTokenRepository;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.mapper.PersonMapper;
import com.quinvoracode.iecmcr.identity.repository.PersonRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.identity.service.UserService;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.teacher.dto.TeacherRequest;
import com.quinvoracode.iecmcr.teacher.dto.TeacherResponse;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import com.quinvoracode.iecmcr.teacher.mapper.TeacherMapper;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import com.quinvoracode.iecmcr.teacher.service.TeacherService;
import com.quinvoracode.iecmcr.teacher.specification.TeacherSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherServiceImpl implements TeacherService {

    private static final String CODE_PREFIX = "D";

    private final TeacherRepository teacherRepository;
    private final PersonRepository personRepository;
    private final UserRepository userRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final UserService userService;
    private final PersonMapper personMapper;
    private final TeacherMapper teacherMapper;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserPrincipalService userPrincipalService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TeacherResponse> search(String search, TeacherStatus status, Pageable pageable) {
        Specification<Teacher> specification = Specification.allOf(
                TeacherSpecifications.matching(search),
                TeacherSpecifications.withStatus(status));
        return PageResponse.from(teacherRepository.findAll(specification, pageable), this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherResponse> listActive() {
        Specification<Teacher> specification = TeacherSpecifications.withStatus(TeacherStatus.ACTIVE);
        return teacherRepository.findAll(specification, Sort.by("person.paternalSurname", "person.firstName")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponse get(Long teacherId) {
        return toResponse(require(teacherId));
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponse getCurrentTeacherProfile() {
        return toResponse(require(SecurityUtils.currentTeacherId()));
    }

    @Override
    @Transactional
    public TeacherResponse create(TeacherRequest request) {
        if (personRepository.existsByDocumentTypeAndDocumentNumber(
                request.person().documentType(), request.person().documentNumber().trim().toUpperCase())) {
            throw new ConflictException("Ya existe una persona registrada con ese documento");
        }

        Person person = personRepository.save(personMapper.toEntity(request.person()));
        Teacher teacher = Teacher.builder()
                .person(person)
                .teacherCode(nextTeacherCode())
                .status(TeacherStatus.ACTIVE)
                .specialty(request.specialty())
                .hireDate(request.hireDate() == null ? LocalDate.now() : request.hireDate())
                .build();
        teacherRepository.save(teacher);

        if (request.createCredentials() == null || request.createCredentials()) {
            userService.provisionAccount(person, RoleCode.DOCENTE, null,
                    appProperties.security().defaultPassword());
        }

        auditService.record("TEACHER_CREATED", "Teacher", teacher.getId(),
                "Se registro al docente " + person.getFullName());
        return toResponse(teacher);
    }

    @Override
    @Transactional
    public TeacherResponse update(Long teacherId, TeacherRequest request) {
        Teacher teacher = require(teacherId);
        Person person = teacher.getPerson();
        String documentNumber = request.person().documentNumber().trim().toUpperCase();
        if (personRepository.existsByDocumentTypeAndDocumentNumberAndIdNot(
                request.person().documentType(), documentNumber, person.getId())) {
            throw new ConflictException("Ya existe otra persona registrada con ese documento");
        }

        personMapper.apply(request.person(), person);
        teacher.setSpecialty(request.specialty());
        teacher.setHireDate(request.hireDate());

        auditService.record("TEACHER_UPDATED", "Teacher", teacherId,
                "Se actualizo al docente " + person.getFullName());
        return toResponse(teacher);
    }

    @Override
    @Transactional
    public TeacherResponse changeStatus(Long teacherId, TeacherStatus status) {
        Teacher teacher = require(teacherId);
        if (status == TeacherStatus.INACTIVE) {
            long assigned = courseAssignmentRepository.countByTeacherIdAndActiveTrue(teacherId);
            if (assigned > 0) {
                throw new BusinessException(
                        "El docente tiene " + assigned + " cursos asignados, reasignelos antes de desactivarlo");
            }
        }
        teacher.setStatus(status);
        userRepository.findByPersonId(teacher.getPerson().getId()).ifPresent(user -> {
            user.setStatus(status == TeacherStatus.ACTIVE ? UserStatus.ACTIVE : UserStatus.INACTIVE);
            // Sin esto el docente desactivado seguia usando el portal hasta que vencieran la cache y sus tokens
            if (status != TeacherStatus.ACTIVE) {
                refreshTokenRepository.revokeAllForUser(user.getId(), OffsetDateTime.now());
            }
            userPrincipalService.evict(user.getId());
        });

        auditService.record("TEACHER_STATUS_CHANGED", "Teacher", teacherId, "Nuevo estado: " + status);
        return toResponse(teacher);
    }

    @Override
    @Transactional(readOnly = true)
    public Teacher require(Long teacherId) {
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> ResourceNotFoundException.of("Docente", teacherId));
    }

    private TeacherResponse toResponse(Teacher teacher) {
        return teacherMapper.toResponse(
                teacher,
                courseAssignmentRepository.countByTeacherIdAndActiveTrue(teacher.getId()),
                userRepository.findByPersonId(teacher.getPerson().getId()).orElse(null));
    }

    private String nextTeacherCode() {
        String prefix = CODE_PREFIX + LocalDate.now().getYear();
        String max = teacherRepository.findMaxCodeByPrefix(prefix).orElse(null);
        int sequence = 1;
        if (max != null && max.length() > prefix.length()) {
            sequence = Integer.parseInt(max.substring(prefix.length())) + 1;
        }
        return "%s%03d".formatted(prefix, sequence);
    }
}
