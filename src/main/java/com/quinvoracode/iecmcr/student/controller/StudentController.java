package com.quinvoracode.iecmcr.student.controller;

import com.quinvoracode.iecmcr.enrollment.dto.EnrollmentResponse;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.student.dto.StudentRequest;
import com.quinvoracode.iecmcr.student.dto.StudentResponse;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.student.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Alumnos")
@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final EnrollmentService enrollmentService;

    @Operation(summary = "Busqueda paginada de alumnos")
    @GetMapping
    @PreAuthorize("@access.canView('ADMIN_STUDENTS')")
    public ResponseEntity<PageResponse<StudentResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) Long gradeId,
            @PageableDefault(size = 20, sort = "person.paternalSurname") Pageable pageable) {
        return ResponseEntity.ok(studentService.search(search, status, sectionId, gradeId, pageable));
    }

    @Operation(summary = "Perfil del alumno autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('PROFILE')")
    public ResponseEntity<StudentResponse> myProfile() {
        return ResponseEntity.ok(studentService.getCurrentStudentProfile());
    }

    @Operation(summary = "Detalle de un alumno")
    @GetMapping("/{studentId}")
    @PreAuthorize("@access.canView('ADMIN_STUDENTS')")
    public ResponseEntity<StudentResponse> get(@PathVariable Long studentId) {
        return ResponseEntity.ok(studentService.get(studentId));
    }

    @Operation(summary = "Historial de matriculas de un alumno")
    @GetMapping("/{studentId}/enrollments")
    @PreAuthorize("@access.canView('ADMIN_STUDENTS')")
    public ResponseEntity<List<EnrollmentResponse>> enrollments(@PathVariable Long studentId) {
        return ResponseEntity.ok(enrollmentService.history(studentId));
    }

    @Operation(summary = "Registra un alumno, su credencial y opcionalmente su matricula")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_STUDENTS')")
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.create(request));
    }

    @Operation(summary = "Actualiza los datos de un alumno")
    @PutMapping("/{studentId}")
    @PreAuthorize("@access.canUpdate('ADMIN_STUDENTS')")
    public ResponseEntity<StudentResponse> update(@PathVariable Long studentId,
                                                  @Valid @RequestBody StudentRequest request) {
        return ResponseEntity.ok(studentService.update(studentId, request));
    }

    @Operation(summary = "Activa o desactiva un alumno")
    @PatchMapping("/{studentId}/status")
    @PreAuthorize("@access.canUpdate('ADMIN_STUDENTS')")
    public ResponseEntity<StudentResponse> changeStatus(@PathVariable Long studentId,
                                                        @RequestParam StudentStatus status) {
        return ResponseEntity.ok(studentService.changeStatus(studentId, status));
    }
}
