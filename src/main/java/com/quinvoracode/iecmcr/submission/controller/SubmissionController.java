package com.quinvoracode.iecmcr.submission.controller;

import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.submission.dto.GradeSubmissionRequest;
import com.quinvoracode.iecmcr.submission.dto.QuizAttemptResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmissionResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmitQuizAttemptRequest;
import com.quinvoracode.iecmcr.submission.dto.SubmitRequest;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.service.QuizAttemptService;
import com.quinvoracode.iecmcr.submission.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "Entregas")
@RestController
@RequestMapping("/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;
    private final QuizAttemptService quizAttemptService;

    @Operation(summary = "Entregas del alumno autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<PageResponse<SubmissionResponse>> mySubmissions(
            @RequestParam(required = false) SubmissionStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(submissionService.listForCurrentStudent(status, pageable));
    }

    @Operation(summary = "Entrega del alumno autenticado para un trabajo")
    @GetMapping("/me/assignments/{assignmentId}")
    @PreAuthorize("@access.canView('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<SubmissionResponse> mySubmission(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(submissionService.getMySubmission(assignmentId));
    }

    @Operation(summary = "Entregas recibidas para un trabajo")
    @GetMapping("/assignments/{assignmentId}")
    @PreAuthorize("@access.canView('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<List<SubmissionResponse>> byAssignment(@PathVariable Long assignmentId,
                                                                 @RequestParam(required = false) SubmissionStatus status) {
        return ResponseEntity.ok(submissionService.listByAssignment(assignmentId, status));
    }

    @Operation(summary = "Detalle de una entrega")
    @GetMapping("/{submissionId}")
    public ResponseEntity<SubmissionResponse> get(@PathVariable Long submissionId) {
        return ResponseEntity.ok(submissionService.get(submissionId));
    }

    @Operation(summary = "Adjunta un archivo a la entrega, hasta 50 MB")
    @PostMapping(value = "/{submissionId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<AttachmentResponse> addFile(@PathVariable Long submissionId,
                                                      @RequestPart("file") MultipartFile file,
                                                      @RequestParam(required = false) String label) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.addFile(submissionId, file, label));
    }

    @Operation(summary = "Adjunta un enlace a la entrega")
    @PostMapping("/{submissionId}/links")
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<AttachmentResponse> addLink(@PathVariable Long submissionId,
                                                      @Valid @RequestBody LinkAttachmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.addLink(submissionId, request));
    }

    @Operation(summary = "Elimina un adjunto de la entrega")
    @DeleteMapping("/{submissionId}/attachments/{attachmentId}")
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<MessageResponse> removeAttachment(@PathVariable Long submissionId,
                                                            @PathVariable Long attachmentId) {
        submissionService.removeAttachment(submissionId, attachmentId);
        return ResponseEntity.ok(MessageResponse.of("Adjunto eliminado"));
    }

    @Operation(summary = "Envia la entrega al docente")
    @PostMapping("/{submissionId}/submit")
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<SubmissionResponse> submit(@PathVariable Long submissionId,
                                                     @RequestBody(required = false) @Valid SubmitRequest request) {
        return ResponseEntity.ok(submissionService.submit(submissionId, request));
    }

    @Operation(summary = "Registra la nota y retroalimentacion de una entrega")
    @PatchMapping("/{submissionId}/grade")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<SubmissionResponse> grade(@PathVariable Long submissionId,
                                                    @Valid @RequestBody GradeSubmissionRequest request) {
        return ResponseEntity.ok(submissionService.grade(submissionId, request));
    }

    @Operation(summary = "Inicia un intento del cuestionario")
    @PostMapping("/quizzes/{assignmentId}/attempts")
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<QuizAttemptResponse> startAttempt(@PathVariable Long assignmentId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizAttemptService.start(assignmentId));
    }

    @Operation(summary = "Envia las respuestas de un intento de cuestionario")
    @PostMapping("/quizzes/attempts/{attemptId}/submit")
    @PreAuthorize("@access.canUpdate('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<QuizAttemptResponse> submitAttempt(@PathVariable Long attemptId,
                                                             @Valid @RequestBody SubmitQuizAttemptRequest request) {
        return ResponseEntity.ok(quizAttemptService.submit(attemptId, request));
    }

    @Operation(summary = "Intentos del alumno autenticado para un cuestionario")
    @GetMapping("/quizzes/{assignmentId}/attempts")
    @PreAuthorize("@access.canView('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<List<QuizAttemptResponse>> myAttempts(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(quizAttemptService.myAttempts(assignmentId));
    }
}
