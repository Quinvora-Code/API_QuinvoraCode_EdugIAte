package com.quinvoracode.iecmcr.assignment.service.impl;

import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.repository.AcademicPeriodRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentRequest;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentStatsResponse;
import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.entity.AssignmentAttachment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.mapper.AssignmentMapper;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentAttachmentRepository;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.assignment.repository.QuizRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.notification.enums.NotificationType;
import com.quinvoracode.iecmcr.notification.service.NotificationService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.shared.tx.Transactions;
import com.quinvoracode.iecmcr.storage.dto.PendingUpload;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.enums.AttachmentType;
import com.quinvoracode.iecmcr.storage.enums.FileScope;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssignmentServiceImpl implements AssignmentService {

    private static final List<SubmissionStatus> DELIVERED_STATUSES =
            List.of(SubmissionStatus.SUBMITTED, SubmissionStatus.GRADED, SubmissionStatus.RETURNED);
    private static final AssignmentStatsResponse EMPTY_STATS = new AssignmentStatsResponse(0, 0, 0, 0, 0, null);

    private final AssignmentRepository assignmentRepository;
    private final AssignmentAttachmentRepository attachmentRepository;
    private final QuizRepository quizRepository;
    private final SubmissionRepository submissionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AcademicPeriodRepository academicPeriodRepository;
    private final CourseAssignmentService courseAssignmentService;
    private final AcademicYearService academicYearService;
    private final StorageService storageService;
    private final NotificationService notificationService;
    private final AssignmentMapper assignmentMapper;
    private final AuditService auditService;
    private final Transactions transactions;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssignmentResponse> listForTeacher(Long courseAssignmentId, AssignmentStatus status,
                                                           Pageable pageable) {
        Long teacherId = SecurityUtils.currentTeacherId();
        Long academicYearId = academicYearService.requireActive().getId();
        return toPage(assignmentRepository.findForTeacher(teacherId, courseAssignmentId, status, academicYearId, pageable),
                true);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssignmentResponse> listForCurrentStudent(Long courseAssignmentId, Pageable pageable) {
        Enrollment enrollment = requireStudentEnrollment();
        return toPage(assignmentRepository.findForSection(enrollment.getSection().getId(),
                List.of(AssignmentStatus.PUBLISHED, AssignmentStatus.CLOSED), courseAssignmentId, pageable), false);
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentResponse get(Long assignmentId) {
        Assignment assignment = require(assignmentId);
        return toResponse(assignment, assertReadable(assignment));
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCanView(Long assignmentId) {
        assertReadable(require(assignmentId));
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCanView(Assignment assignment) {
        assertReadable(assignment);
    }

    @Override
    @Transactional
    public AssignmentResponse create(AssignmentRequest request) {
        Long teacherId = SecurityUtils.currentTeacherId();
        CourseAssignment courseAssignment = courseAssignmentService
                .requireOwnedByTeacher(request.courseAssignmentId(), teacherId);
        validateDates(request);

        Assignment assignment = Assignment.builder()
                .courseAssignment(courseAssignment)
                .academicPeriod(resolvePeriod(request, courseAssignment))
                .title(request.title().trim())
                .description(request.description())
                .type(request.type())
                .maxScore(request.maxScore())
                .startDate(request.startDate())
                .dueDate(request.dueDate())
                .allowLate(request.allowLate())
                .latePenaltyPercent(request.latePenaltyPercent() == null
                        ? BigDecimal.ZERO : request.latePenaltyPercent())
                .status(AssignmentStatus.DRAFT)
                .build();
        assignmentRepository.save(assignment);
        saveLinks(assignment, request.links());

        auditService.record("ASSIGNMENT_CREATED", "Assignment", assignment.getId(),
                "Se creo el trabajo " + assignment.getTitle());
        return toResponse(assignment, true);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_UPCOMING, allEntries = true)
    public AssignmentResponse update(Long assignmentId, AssignmentRequest request) {
        Assignment assignment = requireOwned(assignmentId);
        if (assignment.getStatus() == AssignmentStatus.ARCHIVED) {
            throw new BusinessException("No se puede modificar un trabajo archivado");
        }
        validateDates(request);

        CourseAssignment courseAssignment = courseAssignmentService
                .requireOwnedByTeacher(request.courseAssignmentId(), SecurityUtils.currentTeacherId());

        if (assignment.getStatus() == AssignmentStatus.PUBLISHED
                && !assignment.getCourseAssignment().getId().equals(courseAssignment.getId())) {
            throw new BusinessException("No se puede cambiar el curso de un trabajo ya publicado");
        }

        assignment.setCourseAssignment(courseAssignment);
        assignment.setAcademicPeriod(resolvePeriod(request, courseAssignment));
        assignment.setTitle(request.title().trim());
        assignment.setDescription(request.description());
        assignment.setType(request.type());
        assignment.setMaxScore(request.maxScore());
        assignment.setStartDate(request.startDate());
        assignment.setDueDate(request.dueDate());
        assignment.setAllowLate(request.allowLate());
        assignment.setLatePenaltyPercent(request.latePenaltyPercent() == null
                ? BigDecimal.ZERO : request.latePenaltyPercent());

        auditService.record("ASSIGNMENT_UPDATED", "Assignment", assignmentId,
                "Se actualizo el trabajo " + assignment.getTitle());
        return toResponse(assignment, true);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_UPCOMING, allEntries = true)
    public AssignmentResponse publish(Long assignmentId) {
        Assignment assignment = requireOwned(assignmentId);
        if (assignment.getStatus() == AssignmentStatus.PUBLISHED) {
            return toResponse(assignment, true);
        }
        if (assignment.getType() == AssignmentType.QUIZ && !quizRepository.existsByAssignmentId(assignmentId)) {
            throw new BusinessException("Debe configurar el cuestionario antes de publicar el trabajo");
        }

        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assignment.setPublishedAt(OffsetDateTime.now());
        createPendingSubmissions(assignment);
        notifyStudents(assignment);

        auditService.record("ASSIGNMENT_PUBLISHED", "Assignment", assignmentId,
                "Se publico el trabajo " + assignment.getTitle());
        return toResponse(assignment, true);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_UPCOMING, allEntries = true)
    public AssignmentResponse close(Long assignmentId) {
        Assignment assignment = requireOwned(assignmentId);
        assignment.setStatus(AssignmentStatus.CLOSED);
        submissionRepository.markPendingAsMissing(assignmentId, OffsetDateTime.now());

        auditService.record("ASSIGNMENT_CLOSED", "Assignment", assignmentId,
                "Se cerro el trabajo " + assignment.getTitle());
        return toResponse(assignment, true);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_UPCOMING, allEntries = true)
    public void delete(Long assignmentId) {
        Assignment assignment = requireOwned(assignmentId);
        if (assignment.getStatus() == AssignmentStatus.PUBLISHED
                && submissionRepository.existsByAssignmentIdAndStatusIn(assignmentId, DELIVERED_STATUSES)) {
            throw new BusinessException("No se puede eliminar un trabajo con entregas registradas");
        }
        if (assignment.getStatus() == AssignmentStatus.DRAFT) {
            List<AssignmentAttachment> attachments = attachmentRepository.findByAssignmentId(assignmentId);
            List<Long> fileIds = attachments.stream()
                    .filter(attachment -> attachment.getFile() != null)
                    .map(attachment -> attachment.getFile().getId())
                    .toList();
            attachmentRepository.deleteAll(attachments);
            fileIds.forEach(storageService::delete);
            assignmentRepository.delete(assignment);
        } else {
            assignment.setStatus(AssignmentStatus.ARCHIVED);
        }
        auditService.record("ASSIGNMENT_DELETED", "Assignment", assignmentId,
                "Se elimino el trabajo " + assignment.getTitle());
    }

    /** El archivo se sube sin transaccion abierta para no retener una conexion durante la transferencia. */
    @Override
    public AttachmentResponse addFileAttachment(Long assignmentId, MultipartFile file, String label) {
        transactions.read(() -> requireOwned(assignmentId));
        PendingUpload upload = storageService.uploadDocument(file, FileScope.ASSIGNMENT);
        try {
            return transactions.write(() -> {
                Assignment assignment = requireOwned(assignmentId);
                FileObject stored = storageService.register(upload);
                AssignmentAttachment attachment = attachmentRepository.save(AssignmentAttachment.builder()
                        .assignment(assignment)
                        .type(AttachmentType.FILE)
                        .file(stored)
                        .label(label == null || label.isBlank() ? stored.getOriginalName() : label)
                        .createdAt(OffsetDateTime.now())
                        .build());
                return assignmentMapper.toResponse(attachment);
            });
        } catch (RuntimeException ex) {
            storageService.discard(upload);
            throw ex;
        }
    }

    @Override
    @Transactional
    public AttachmentResponse addLinkAttachment(Long assignmentId, LinkAttachmentRequest request) {
        Assignment assignment = requireOwned(assignmentId);
        AssignmentAttachment attachment = attachmentRepository.save(AssignmentAttachment.builder()
                .assignment(assignment)
                .type(AttachmentType.LINK)
                .url(request.url().trim())
                .label(request.label() == null || request.label().isBlank() ? request.url() : request.label())
                .createdAt(OffsetDateTime.now())
                .build());
        return assignmentMapper.toResponse(attachment);
    }

    @Override
    @Transactional
    public void removeAttachment(Long assignmentId, Long attachmentId) {
        requireOwned(assignmentId);
        AssignmentAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Adjunto", attachmentId));
        if (!attachment.getAssignment().getId().equals(assignmentId)) {
            throw new BusinessException("El adjunto no pertenece al trabajo indicado");
        }
        Long fileId = attachment.getFile() == null ? null : attachment.getFile().getId();
        attachmentRepository.delete(attachment);
        if (fileId != null) {
            storageService.delete(fileId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Assignment require(Long assignmentId) {
        return assignmentRepository.findDetailedById(assignmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Trabajo", assignmentId));
    }

    @Override
    @Transactional(readOnly = true)
    public Assignment requireOwned(Long assignmentId) {
        Assignment assignment = require(assignmentId);
        Long teacherId = SecurityUtils.currentTeacherId();
        if (!assignment.getCourseAssignment().getTeacher().getId().equals(teacherId)) {
            throw new AccessDeniedOperationException("El trabajo no pertenece al docente autenticado");
        }
        return assignment;
    }

    private AssignmentResponse toResponse(Assignment assignment, boolean includeStats) {
        return toResponses(List.of(assignment), includeStats).get(assignment.getId());
    }

    private PageResponse<AssignmentResponse> toPage(Page<Assignment> page, boolean includeStats) {
        Map<Long, AssignmentResponse> responses = toResponses(page.getContent(), includeStats);
        return PageResponse.from(page, assignment -> responses.get(assignment.getId()));
    }

    /**
     * Arma las respuestas de varios trabajos con tres consultas en total (adjuntos, cuestionarios y
     * estadisticas). Antes eran hasta tres consultas por cada trabajo de la pagina.
     */
    private Map<Long, AssignmentResponse> toResponses(List<Assignment> assignments, boolean includeStats) {
        if (assignments.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = assignments.stream().map(Assignment::getId).toList();
        Map<Long, List<AssignmentAttachment>> attachments = attachmentRepository.findByAssignmentIdIn(ids).stream()
                .collect(Collectors.groupingBy(attachment -> attachment.getAssignment().getId()));
        Set<Long> withQuiz = Set.copyOf(quizRepository.findAssignmentIdsWithQuiz(ids));
        Map<Long, AssignmentStatsResponse> stats = includeStats ? statsOf(ids) : Map.of();

        Map<Long, AssignmentResponse> responses = new LinkedHashMap<>();
        for (Assignment assignment : assignments) {
            responses.put(assignment.getId(), assignmentMapper.toResponse(assignment,
                    attachments.getOrDefault(assignment.getId(), List.of()),
                    withQuiz.contains(assignment.getId()),
                    includeStats ? stats.getOrDefault(assignment.getId(), EMPTY_STATS) : null));
        }
        return responses;
    }

    private Map<Long, AssignmentStatsResponse> statsOf(List<Long> assignmentIds) {
        Map<Long, AssignmentStatsResponse> stats = new HashMap<>();
        for (Object[] row : submissionRepository.summarizeByAssignments(assignmentIds)) {
            stats.put((Long) row[0], new AssignmentStatsResponse(
                    asLong(row[1]),
                    asLong(row[2]),
                    asLong(row[3]),
                    asLong(row[4]),
                    asLong(row[5]),
                    row[6] == null ? null : ((Number) row[6]).doubleValue()));
        }
        return stats;
    }

    private static long asLong(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private void createPendingSubmissions(Assignment assignment) {
        submissionRepository.createPendingForSection(assignment.getId(),
                assignment.getCourseAssignment().getSection().getId(), SecurityUtils.currentUserIdOrNull());
    }

    private void notifyStudents(Assignment assignment) {
        notificationService.pushToSectionStudents(
                assignment.getCourseAssignment().getSection().getId(),
                NotificationType.ASSIGNMENT_PUBLISHED,
                "Nuevo trabajo: " + assignment.getTitle(),
                "%s - entrega hasta el %s".formatted(
                        assignment.getCourseAssignment().getCourse().getName(),
                        assignment.getDueDate().toLocalDate()),
                "Assignment", assignment.getId());
    }

    private void saveLinks(Assignment assignment, List<LinkAttachmentRequest> links) {
        if (links == null || links.isEmpty()) {
            return;
        }
        List<AssignmentAttachment> attachments = links.stream()
                .map(link -> AssignmentAttachment.builder()
                        .assignment(assignment)
                        .type(AttachmentType.LINK)
                        .url(link.url().trim())
                        .label(link.label() == null || link.label().isBlank() ? link.url() : link.label())
                        .createdAt(OffsetDateTime.now())
                        .build())
                .toList();
        attachmentRepository.saveAll(attachments);
    }

    private AcademicPeriod resolvePeriod(AssignmentRequest request, CourseAssignment courseAssignment) {
        if (request.academicPeriodId() != null) {
            return academicPeriodRepository.findById(request.academicPeriodId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Periodo academico", request.academicPeriodId()));
        }
        return academicYearService
                .findPeriodIdFor(courseAssignment.getSection().getAcademicYear().getId(),
                        request.startDate().toLocalDate())
                .map(academicPeriodRepository::getReferenceById)
                .orElse(null);
    }

    private void validateDates(AssignmentRequest request) {
        if (!request.dueDate().isAfter(request.startDate())) {
            throw new BusinessException("La fecha de entrega debe ser posterior a la fecha de inicio");
        }
    }

    private boolean assertReadable(Assignment assignment) {
        AppUserDetails user = SecurityUtils.currentUser();
        boolean teacherView = user.getTeacherId() != null
                && assignment.getCourseAssignment().getTeacher().getId().equals(user.getTeacherId());
        if (teacherView || user.getRoleCode().isAdministrative()) {
            return true;
        }
        assertVisibleToStudent(assignment);
        return false;
    }

    private void assertVisibleToStudent(Assignment assignment) {
        Enrollment enrollment = requireStudentEnrollment();
        boolean sameSection = enrollment.getSection().getId()
                .equals(assignment.getCourseAssignment().getSection().getId());
        boolean visibleStatus = assignment.getStatus() == AssignmentStatus.PUBLISHED
                || assignment.getStatus() == AssignmentStatus.CLOSED;
        if (!sameSection || !visibleStatus) {
            throw new AccessDeniedOperationException("El trabajo no esta disponible para el alumno");
        }
    }

    private Enrollment requireStudentEnrollment() {
        return enrollmentRepository
                .findActiveEnrollment(SecurityUtils.currentStudentId(), EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException("El alumno no cuenta con una matricula activa"));
    }
}
