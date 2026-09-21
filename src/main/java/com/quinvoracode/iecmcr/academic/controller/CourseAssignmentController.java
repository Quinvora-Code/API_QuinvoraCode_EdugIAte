package com.quinvoracode.iecmcr.academic.controller;

import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Asignacion de cursos")
@RestController
@RequestMapping("/course-assignments")
@RequiredArgsConstructor
public class CourseAssignmentController {

    private final CourseAssignmentService courseAssignmentService;

    @Operation(summary = "Cursos asignados a un docente")
    @GetMapping
    @PreAuthorize("@access.canView('ADMIN_COURSES')")
    public ResponseEntity<List<CourseAssignmentResponse>> listByTeacher(@RequestParam Long teacherId,
                                                                        @RequestParam(required = false) Long academicYearId) {
        return ResponseEntity.ok(courseAssignmentService.listByTeacher(teacherId, academicYearId));
    }

    @Operation(summary = "Cursos del docente autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('TEACHER_COURSES')")
    public ResponseEntity<List<CourseAssignmentResponse>> myCourses() {
        return ResponseEntity.ok(courseAssignmentService.listForCurrentTeacher());
    }

    @Operation(summary = "Cursos del salon del alumno autenticado")
    @GetMapping("/my-section")
    @PreAuthorize("@access.canView('STUDENT_COURSES')")
    public ResponseEntity<List<CourseAssignmentResponse>> myStudentCourses() {
        return ResponseEntity.ok(courseAssignmentService.listForCurrentStudent());
    }

    @Operation(summary = "Detalle de una asignacion de curso")
    @GetMapping("/{courseAssignmentId}")
    public ResponseEntity<CourseAssignmentResponse> get(@PathVariable Long courseAssignmentId) {
        return ResponseEntity.ok(courseAssignmentService.get(courseAssignmentId));
    }

    @Operation(summary = "Asigna un curso y docente a un salon")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_COURSES')")
    public ResponseEntity<CourseAssignmentResponse> create(@Valid @RequestBody CourseAssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseAssignmentService.create(request));
    }

    @Operation(summary = "Actualiza una asignacion de curso")
    @PutMapping("/{courseAssignmentId}")
    @PreAuthorize("@access.canUpdate('ADMIN_COURSES')")
    public ResponseEntity<CourseAssignmentResponse> update(@PathVariable Long courseAssignmentId,
                                                           @Valid @RequestBody CourseAssignmentRequest request) {
        return ResponseEntity.ok(courseAssignmentService.update(courseAssignmentId, request));
    }

    @Operation(summary = "Deshabilita una asignacion de curso y su horario")
    @DeleteMapping("/{courseAssignmentId}")
    @PreAuthorize("@access.canDelete('ADMIN_COURSES')")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long courseAssignmentId) {
        courseAssignmentService.delete(courseAssignmentId);
        return ResponseEntity.ok(MessageResponse.of("Asignacion deshabilitada"));
    }
}
