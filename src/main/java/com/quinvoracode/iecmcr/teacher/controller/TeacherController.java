package com.quinvoracode.iecmcr.teacher.controller;

import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.teacher.dto.TeacherRequest;
import com.quinvoracode.iecmcr.teacher.dto.TeacherResponse;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import com.quinvoracode.iecmcr.teacher.service.TeacherService;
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

@Tag(name = "Docentes")
@RestController
@RequestMapping("/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;
    private final CourseAssignmentService courseAssignmentService;

    @Operation(summary = "Busqueda paginada de docentes")
    @GetMapping
    @PreAuthorize("@access.canView('ADMIN_TEACHERS')")
    public ResponseEntity<PageResponse<TeacherResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) TeacherStatus status,
            @PageableDefault(size = 20, sort = "person.paternalSurname") Pageable pageable) {
        return ResponseEntity.ok(teacherService.search(search, status, pageable));
    }

    @Operation(summary = "Docentes activos para selectores")
    @GetMapping("/active")
    @PreAuthorize("@access.canViewAny('ADMIN_TEACHERS', 'ADMIN_SECTIONS', 'ADMIN_COURSES', 'ADMIN_SCHEDULES')")
    public ResponseEntity<List<TeacherResponse>> listActive() {
        return ResponseEntity.ok(teacherService.listActive());
    }

    @Operation(summary = "Perfil del docente autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('PROFILE')")
    public ResponseEntity<TeacherResponse> myProfile() {
        return ResponseEntity.ok(teacherService.getCurrentTeacherProfile());
    }

    @Operation(summary = "Detalle de un docente")
    @GetMapping("/{teacherId}")
    @PreAuthorize("@access.canView('ADMIN_TEACHERS')")
    public ResponseEntity<TeacherResponse> get(@PathVariable Long teacherId) {
        return ResponseEntity.ok(teacherService.get(teacherId));
    }

    @Operation(summary = "Cursos asignados a un docente")
    @GetMapping("/{teacherId}/course-assignments")
    @PreAuthorize("@access.canView('ADMIN_TEACHERS')")
    public ResponseEntity<List<CourseAssignmentResponse>> courseAssignments(
            @PathVariable Long teacherId,
            @RequestParam(required = false) Long academicYearId) {
        return ResponseEntity.ok(courseAssignmentService.listByTeacher(teacherId, academicYearId));
    }

    @Operation(summary = "Registra un docente y su credencial")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_TEACHERS')")
    public ResponseEntity<TeacherResponse> create(@Valid @RequestBody TeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teacherService.create(request));
    }

    @Operation(summary = "Actualiza los datos de un docente")
    @PutMapping("/{teacherId}")
    @PreAuthorize("@access.canUpdate('ADMIN_TEACHERS')")
    public ResponseEntity<TeacherResponse> update(@PathVariable Long teacherId,
                                                  @Valid @RequestBody TeacherRequest request) {
        return ResponseEntity.ok(teacherService.update(teacherId, request));
    }

    @Operation(summary = "Activa o desactiva un docente")
    @PatchMapping("/{teacherId}/status")
    @PreAuthorize("@access.canUpdate('ADMIN_TEACHERS')")
    public ResponseEntity<TeacherResponse> changeStatus(@PathVariable Long teacherId,
                                                        @RequestParam TeacherStatus status) {
        return ResponseEntity.ok(teacherService.changeStatus(teacherId, status));
    }
}
