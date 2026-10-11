package com.quinvoracode.iecmcr.submission.service.impl;

import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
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
import com.quinvoracode.iecmcr.submission.dto.GradeSubmissionRequest;
import com.quinvoracode.iecmcr.submission.dto.SubmissionResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmitRequest;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.entity.SubmissionAttachment;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.mapper.SubmissionMapper;
import com.quinvoracode.iecmcr.submission.repository.SubmissionAttachmentRepository;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import com.quinvoracode.iecmcr.submission.service.SubmissionService;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final SubmissionAttachmentRepository attachmentRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final AssignmentService assignmentService;
    private final StorageService storageService;
    private final NotificationService notificationService;
    private final SubmissionMapper submissionMapper;
    private final AuditService auditService;
    private final Transactions transactions;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SubmissionResponse> listForCurrentStudent(SubmissionStatus status, Pageable pageable) {
        Long studentId = SecurityUtils.currentStudentId();
        Page<Submission> page = submissionRepository.findByStudent(studentId, status, pageable);
        Map<Long, List<SubmissionAttachment>> attachments = attachmentsOf(page.getContent());
        return PageResponse.from(page, submission -> submissionMapper.toResponse(submission,
                attachments.getOrDefault(submission.getId(), List.of())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionResponse> listByAssignment(Long assignmentId, SubmissionStatus status) {
        assignmentService.requireOwned(assignmentId);
        List<Submission> submissions = submissionRepository.findByAssignment(assignmentId, status);
        Map<Long, List<SubmissionAttachment>> attachments = attachmentsOf(submissions);
        return submissions.stream()
                .map(submission -> submissionMapper.toResponse(submission,
                        attachments.getOrDefault(submission.getId(), List.of())))
                .toList();
    }

    @Override
    @Transactional
    public SubmissionResponse getMySubmission(Long assignmentId) {
        Long studentId = SecurityUtils.currentStudentId();
        Optional<Submission> existing = submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        // Antes se creaba la entrega para cualquier id, incluso borradores o trabajos de otro salon
        Assignment assignment = assignmentService.require(assignmentId);
        assignmentService.assertCanView(assignment);
        submissionRepository.createPendingIfAbsent(assignmentId, studentId, SecurityUtils.currentUserIdOrNull());
        return toResponse(submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Entrega del trabajo", assignmentId)));
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionResponse get(Long submissionId) {
        Submission submission = require(submissionId);
        assertCanRead(submission);
        return toResponse(submission);
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCanView(Long submissionId) {
        assertCanRead(require(submissionId));
    }

    /**
     * El archivo se sube al almacenamiento sin transaccion abierta; antes cada subida retenia una conexion del
     * pool durante toda la transferencia y, cerca de la hora de entrega, el pool se agotaba.
     */
    @Override
    public AttachmentResponse addFile(Long submissionId, MultipartFile file, String label) {
        transactions.read(() -> assertEditable(requireOwnedByCurrentStudent(submissionId)));
        PendingUpload upload = storageService.uploadDocument(file, FileScope.SUBMISSION);
        try {
            return transactions.write(() -> {
                Submission submission = requireOwnedByCurrentStudent(submissionId);
                assertEditable(submission);
                FileObject stored = storageService.register(upload);
                SubmissionAttachment attachment = attachmentRepository.save(SubmissionAttachment.builder()
                        .submission(submission)
                        .type(AttachmentType.FILE)
                        .file(stored)
                        .label(label == null || label.isBlank() ? stored.getOriginalName() : label)
                        .createdAt(OffsetDateTime.now())
                        .build());
                return submissionMapper.toResponse(attachment);
            });
        } catch (RuntimeException ex) {
            storageService.discard(upload);
            throw ex;
        }
    }

    @Override
    @Transactional
    public AttachmentResponse addLink(Long submissionId, LinkAttachmentRequest request) {
        Submission submission = requireOwnedByCurrentStudent(submissionId);
        assertEditable(submission);

        SubmissionAttachment attachment = attachmentRepository.save(SubmissionAttachment.builder()
                .submission(submission)
                .type(AttachmentType.LINK)
                .url(request.url().trim())
                .label(request.label() == null || request.label().isBlank() ? request.url() : request.label())
                .createdAt(OffsetDateTime.now())
                .build());
        return submissionMapper.toResponse(attachment);
    }

    @Override
    @Transactional
    public void removeAttachment(Long submissionId, Long attachmentId) {
        Submission submission = requireOwnedByCurrentStudent(submissionId);
        assertEditable(submission);

        SubmissionAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Adjunto", attachmentId));
        if (!attachment.getSubmission().getId().equals(submissionId)) {
            throw new BusinessException("El adjunto no pertenece a la entrega indicada");
        }
        Long fileId = attachment.getFile() == null ? null : attachment.getFile().getId();
        attachmentRepository.delete(attachment);
        if (fileId != null) {
            storageService.delete(fileId);
        }
    }

    @Override
    @Transactional
    public SubmissionResponse submit(Long submissionId, SubmitRequest request) {
        Submission submission = requireOwnedByCurrentStudent(submissionId);
        Assignment assignment = submission.getAssignment();
        assertEditable(submission);

        if (assignment.getType() != AssignmentType.QUIZ && !attachmentRepository.existsBySubmissionId(submissionId)) {
            throw new BusinessException("Debe adjuntar al menos un archivo o enlace antes de enviar el trabajo");
        }

        OffsetDateTime now = OffsetDateTime.now();
        submission.setStudentNote(request == null ? null : request.studentNote());
        submission.setSubmittedAt(now);
        submission.setLate(now.isAfter(assignment.getDueDate()));
        submission.setStatus(SubmissionStatus.SUBMITTED);

        notifyTeacher(submission);
        auditService.record("SUBMISSION_SENT", "Submission", submissionId,
                "Entrega del trabajo " + assignment.getTitle());
        return toResponse(submission);
    }

    @Override
    @Transactional
    public SubmissionResponse grade(Long submissionId, GradeSubmissionRequest request) {
        Submission submission = require(submissionId);
        Long teacherId = SecurityUtils.currentTeacherId();
        Assignment assignment = submission.getAssignment();

        if (!assignment.getCourseAssignment().getTeacher().getId().equals(teacherId)) {
            throw new AccessDeniedOperationException("El trabajo no pertenece al docente autenticado");
        }
        if (request.score().compareTo(assignment.getMaxScore()) > 0) {
            throw new BusinessException("La nota no puede superar el maximo de " + assignment.getMaxScore());
        }
        if (submission.getStatus() == SubmissionStatus.PENDING) {
            throw new BusinessException("El alumno aun no realiza la entrega");
        }

        submission.setScore(applyLatePenalty(request.score(), submission));
        submission.setFeedback(request.feedback());
        submission.setGradedAt(OffsetDateTime.now());
        submission.setGradedBy(teacherRepository.getReferenceById(teacherId));
        submission.setStatus(request.returnToStudent() ? SubmissionStatus.RETURNED : SubmissionStatus.GRADED);

        notifyStudent(submission);
        auditService.record("SUBMISSION_GRADED", "Submission", submissionId,
                "Nota registrada: " + submission.getScore());
        return toResponse(submission);
    }

    @Override
    @Transactional(readOnly = true)
    public Submission requireOwnedByCurrentStudent(Long submissionId) {
        Submission submission = require(submissionId);
        if (!submission.getStudent().getId().equals(SecurityUtils.currentStudentId())) {
            throw new AccessDeniedOperationException("La entrega no pertenece al alumno autenticado");
        }
        return submission;
    }

    private BigDecimal applyLatePenalty(BigDecimal score, Submission submission) {
        BigDecimal penalty = submission.getAssignment().getLatePenaltyPercent();
        if (!submission.isLate() || penalty == null || penalty.signum() <= 0) {
            return score;
        }
        BigDecimal factor = BigDecimal.ONE.subtract(penalty.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return score.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    private void assertEditable(Submission submission) {
        Assignment assignment = submission.getAssignment();
        if (submission.getStatus() == SubmissionStatus.GRADED || submission.getStatus() == SubmissionStatus.RETURNED) {
            throw new BusinessException("La entrega ya fue calificada y no admite cambios");
        }
        if (!assignment.isOpenForSubmission(OffsetDateTime.now())) {
            throw new BusinessException("El plazo de entrega del trabajo ya finalizo");
        }
    }

    private void assertCanRead(Submission submission) {
        AppUserDetails user = SecurityUtils.currentUser();
        if (user.getRoleCode().isAdministrative()) {
            return;
        }
        if (user.getStudentId() != null && submission.getStudent().getId().equals(user.getStudentId())) {
            return;
        }
        if (user.getTeacherId() != null && submission.getAssignment().getCourseAssignment()
                .getTeacher().getId().equals(user.getTeacherId())) {
            return;
        }
        throw new AccessDeniedOperationException("No tiene acceso a esta entrega");
    }

    private void notifyTeacher(Submission submission) {
        Long personId = submission.getAssignment().getCourseAssignment().getTeacher().getPerson().getId();
        userRepository.findIdByPersonId(personId).ifPresent(userId -> notificationService.push(
                userId,
                NotificationType.SUBMISSION_RECEIVED,
                "Nueva entrega recibida",
                "%s entrego %s".formatted(
                        submission.getStudent().getPerson().getListingName(),
                        submission.getAssignment().getTitle()),
                "Submission", submission.getId()));
    }

    private void notifyStudent(Submission submission) {
        Long personId = submission.getStudent().getPerson().getId();
        userRepository.findIdByPersonId(personId).ifPresent(userId -> notificationService.push(
                userId,
                NotificationType.SUBMISSION_GRADED,
                "Tu trabajo fue calificado",
                "%s: %s puntos".formatted(submission.getAssignment().getTitle(), submission.getScore()),
                "Submission", submission.getId()));
    }

    private Map<Long, List<SubmissionAttachment>> attachmentsOf(List<Submission> submissions) {
        if (submissions.isEmpty()) {
            return Map.of();
        }
        return attachmentRepository.findBySubmissionIdIn(submissions.stream().map(Submission::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(attachment -> attachment.getSubmission().getId()));
    }

    private SubmissionResponse toResponse(Submission submission) {
        return submissionMapper.toResponse(submission,
                attachmentRepository.findBySubmissionId(submission.getId()));
    }

    private Submission require(Long submissionId) {
        return submissionRepository.findDetailedById(submissionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Entrega", submissionId));
    }
}
