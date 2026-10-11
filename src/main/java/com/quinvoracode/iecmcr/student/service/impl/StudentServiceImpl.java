package com.quinvoracode.iecmcr.student.service.impl;

import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.auth.repository.RefreshTokenRepository;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.mapper.PersonMapper;
import com.quinvoracode.iecmcr.identity.repository.PersonRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.identity.service.UserService;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.student.dto.StudentRequest;
import com.quinvoracode.iecmcr.student.dto.StudentResponse;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.student.mapper.StudentMapper;
import com.quinvoracode.iecmcr.student.repository.StudentRepository;
import com.quinvoracode.iecmcr.student.service.StudentService;
import com.quinvoracode.iecmcr.student.specification.StudentSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private static final String CODE_PREFIX = "A";

    private final StudentRepository studentRepository;
    private final PersonRepository personRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentService enrollmentService;
    private final AcademicYearService academicYearService;
    private final UserService userService;
    private final PersonMapper personMapper;
    private final StudentMapper studentMapper;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserPrincipalService userPrincipalService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> search(String search, StudentStatus status, Long sectionId, Long gradeId,
                                                Pageable pageable) {
        Long academicYearId = academicYearService.requireActive().getId();
        Specification<Student> specification = Specification.allOf(
                StudentSpecifications.matching(search),
                StudentSpecifications.withStatus(status),
                StudentSpecifications.enrolledInSection(sectionId),
                StudentSpecifications.enrolledInGrade(gradeId, academicYearId));
        Page<Student> page = studentRepository.findAll(specification, pageable);
        List<Student> students = page.getContent();
        if (students.isEmpty()) {
            return PageResponse.from(page, this::toResponse);
        }
        // Matriculas y usuarios de toda la pagina en dos consultas (antes eran dos por alumno)
        Map<Long, Enrollment> enrollments = enrollmentRepository
                .findActiveEnrollments(students.stream().map(Student::getId).toList()).stream()
                .collect(Collectors.toMap(enrollment -> enrollment.getStudent().getId(), Function.identity(), (a, b) -> a));
        Map<Long, User> users = userRepository
                .findByPersonIdIn(students.stream().map(student -> student.getPerson().getId()).toList()).stream()
                .collect(Collectors.toMap(user -> user.getPerson().getId(), Function.identity(), (a, b) -> a));
        return PageResponse.from(page, student -> studentMapper.toResponse(student,
                enrollments.get(student.getId()), users.get(student.getPerson().getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse get(Long studentId) {
        return toResponse(require(studentId));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getCurrentStudentProfile() {
        return toResponse(require(SecurityUtils.currentStudentId()));
    }

    @Override
    @Transactional
    public StudentResponse create(StudentRequest request) {
        if (personRepository.existsByDocumentTypeAndDocumentNumber(
                request.person().documentType(), request.person().documentNumber().trim().toUpperCase())) {
            throw new ConflictException("Ya existe una persona registrada con ese documento");
        }

        Person person = personRepository.save(personMapper.toEntity(request.person()));
        Student student = Student.builder()
                .person(person)
                .studentCode(nextStudentCode())
                .status(StudentStatus.ACTIVE)
                .admissionDate(request.admissionDate() == null ? LocalDate.now() : request.admissionDate())
                .guardianName(request.guardianName())
                .guardianPhone(request.guardianPhone())
                .guardianEmail(request.guardianEmail())
                .guardianRelationship(request.guardianRelationship())
                .observations(request.observations())
                .build();
        studentRepository.save(student);

        if (request.createCredentials() == null || request.createCredentials()) {
            userService.provisionAccount(person, RoleCode.ESTUDIANTE, null,
                    appProperties.security().defaultPassword());
        }
        if (request.sectionId() != null) {
            enrollmentService.enroll(student.getId(), request.sectionId());
        }

        auditService.record("STUDENT_CREATED", "Student", student.getId(),
                "Se registro al alumno " + person.getFullName());
        return toResponse(student);
    }

    @Override
    @Transactional
    public StudentResponse update(Long studentId, StudentRequest request) {
        Student student = require(studentId);
        Person person = student.getPerson();
        String documentNumber = request.person().documentNumber().trim().toUpperCase();
        if (personRepository.existsByDocumentTypeAndDocumentNumberAndIdNot(
                request.person().documentType(), documentNumber, person.getId())) {
            throw new ConflictException("Ya existe otra persona registrada con ese documento");
        }

        personMapper.apply(request.person(), person);
        student.setAdmissionDate(request.admissionDate());
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(request.guardianPhone());
        student.setGuardianEmail(request.guardianEmail());
        student.setGuardianRelationship(request.guardianRelationship());
        student.setObservations(request.observations());

        if (request.sectionId() != null) {
            enrollmentService.transfer(studentId, request.sectionId());
        }

        auditService.record("STUDENT_UPDATED", "Student", studentId,
                "Se actualizo al alumno " + person.getFullName());
        return toResponse(student);
    }

    @Override
    @Transactional
    public StudentResponse changeStatus(Long studentId, StudentStatus status) {
        Student student = require(studentId);
        student.setStatus(status);
        if (status != StudentStatus.ACTIVE) {
            enrollmentService.closeActiveEnrollment(studentId, EnrollmentStatus.WITHDRAWN);
        }
        userRepository.findByPersonId(student.getPerson().getId()).ifPresent(user -> {
            user.setStatus(status == StudentStatus.ACTIVE
                    ? com.quinvoracode.iecmcr.identity.enums.UserStatus.ACTIVE
                    : com.quinvoracode.iecmcr.identity.enums.UserStatus.INACTIVE);
            // Sin esto el alumno retirado seguia usando el portal hasta que vencieran la cache y sus tokens
            if (status != StudentStatus.ACTIVE) {
                refreshTokenRepository.revokeAllForUser(user.getId(), OffsetDateTime.now());
            }
            userPrincipalService.evict(user.getId());
        });
        auditService.record("STUDENT_STATUS_CHANGED", "Student", studentId, "Nuevo estado: " + status);
        return toResponse(student);
    }

    @Override
    @Transactional(readOnly = true)
    public Student require(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Alumno", studentId));
    }

    private StudentResponse toResponse(Student student) {
        Enrollment enrollment = enrollmentRepository
                .findActiveEnrollment(student.getId(), EnrollmentStatus.ACTIVE)
                .orElse(null);
        return studentMapper.toResponse(student, enrollment,
                userRepository.findByPersonId(student.getPerson().getId()).orElse(null));
    }

    private String nextStudentCode() {
        String prefix = CODE_PREFIX + LocalDate.now().getYear();
        String max = studentRepository.findMaxCodeByPrefix(prefix).orElse(null);
        int sequence = 1;
        if (max != null && max.length() > prefix.length()) {
            sequence = Integer.parseInt(max.substring(prefix.length())) + 1;
        }
        return "%s%04d".formatted(prefix, sequence);
    }
}
