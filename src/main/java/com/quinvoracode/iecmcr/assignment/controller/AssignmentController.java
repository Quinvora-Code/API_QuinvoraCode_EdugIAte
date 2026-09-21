package com.quinvoracode.iecmcr.assignment.controller;

import com.quinvoracode.iecmcr.assignment.dto.AssignmentRequest;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizResponse;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assignment.service.QuizService;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Trabajos")
@RestController
@RequestMapping("/assignments")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final QuizService quizService;

    @Operation(summary = "Trabajos creados por el docente autenticado")
    @GetMapping
    @PreAuthorize("@access.canView('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<PageResponse<AssignmentResponse>> listForTeacher(
            @RequestParam(required = false) Long courseAssignmentId,
            @RequestParam(required = false) AssignmentStatus status,
            @PageableDefault(size = 20, sort = "dueDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(assignmentService.listForTeacher(courseAssignmentId, status, pageable));
    }

    @Operation(summary = "Trabajos asignados al alumno autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<PageResponse<AssignmentResponse>> listForStudent(
            @RequestParam(required = false) Long courseAssignmentId,
            @PageableDefault(size = 20, sort = "dueDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(assignmentService.listForCurrentStudent(courseAssignmentId, pageable));
    }

    @Operation(summary = "Detalle de un trabajo")
    @GetMapping("/{assignmentId}")
    public ResponseEntity<AssignmentResponse> get(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(assignmentService.get(assignmentId));
    }

    @Operation(summary = "Crea un trabajo en estado borrador")
    @PostMapping
    @PreAuthorize("@access.canCreate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AssignmentResponse> create(@Valid @RequestBody AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.create(request));
    }

    @Operation(summary = "Actualiza un trabajo")
    @PutMapping("/{assignmentId}")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AssignmentResponse> update(@PathVariable Long assignmentId,
                                                     @Valid @RequestBody AssignmentRequest request) {
        return ResponseEntity.ok(assignmentService.update(assignmentId, request));
    }

    @Operation(summary = "Publica el trabajo y lo habilita para los alumnos")
    @PatchMapping("/{assignmentId}/publish")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AssignmentResponse> publish(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(assignmentService.publish(assignmentId));
    }

    @Operation(summary = "Cierra el trabajo y bloquea nuevas entregas")
    @PatchMapping("/{assignmentId}/close")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AssignmentResponse> close(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(assignmentService.close(assignmentId));
    }

    @Operation(summary = "Elimina o archiva un trabajo")
    @DeleteMapping("/{assignmentId}")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long assignmentId) {
        assignmentService.delete(assignmentId);
        return ResponseEntity.ok(MessageResponse.of("Trabajo eliminado"));
    }

    @Operation(summary = "Adjunta un archivo al trabajo")
    @PostMapping(value = "/{assignmentId}/attachments/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AttachmentResponse> addFile(@PathVariable Long assignmentId,
                                                      @RequestPart("file") MultipartFile file,
                                                      @RequestParam(required = false) String label) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.addFileAttachment(assignmentId, file, label));
    }

    @Operation(summary = "Adjunta un enlace al trabajo")
    @PostMapping("/{assignmentId}/attachments/links")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<AttachmentResponse> addLink(@PathVariable Long assignmentId,
                                                      @Valid @RequestBody LinkAttachmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.addLinkAttachment(assignmentId, request));
    }

    @Operation(summary = "Elimina un adjunto del trabajo")
    @DeleteMapping("/{assignmentId}/attachments/{attachmentId}")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<MessageResponse> removeAttachment(@PathVariable Long assignmentId,
                                                            @PathVariable Long attachmentId) {
        assignmentService.removeAttachment(assignmentId, attachmentId);
        return ResponseEntity.ok(MessageResponse.of("Adjunto eliminado"));
    }

    @Operation(summary = "Configuracion del cuestionario con sus respuestas correctas")
    @GetMapping("/{assignmentId}/quiz")
    @PreAuthorize("@access.canView('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<QuizResponse> getQuiz(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(quizService.getForTeacher(assignmentId));
    }

    @Operation(summary = "Cuestionario visible para el alumno, sin respuestas correctas")
    @GetMapping("/{assignmentId}/quiz/preview")
    @PreAuthorize("@access.canView('STUDENT_ASSIGNMENTS')")
    public ResponseEntity<QuizResponse> getQuizForStudent(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(quizService.getForStudent(assignmentId));
    }

    @Operation(summary = "Crea o reemplaza el cuestionario del trabajo")
    @PutMapping("/{assignmentId}/quiz")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<QuizResponse> saveQuiz(@PathVariable Long assignmentId,
                                                 @Valid @RequestBody QuizRequest request) {
        return ResponseEntity.ok(quizService.save(assignmentId, request));
    }

    @Operation(summary = "Elimina el cuestionario del trabajo")
    @DeleteMapping("/{assignmentId}/quiz")
    @PreAuthorize("@access.canUpdate('TEACHER_ASSIGNMENTS')")
    public ResponseEntity<MessageResponse> deleteQuiz(@PathVariable Long assignmentId) {
        quizService.delete(assignmentId);
        return ResponseEntity.ok(MessageResponse.of("Cuestionario eliminado"));
    }
}
