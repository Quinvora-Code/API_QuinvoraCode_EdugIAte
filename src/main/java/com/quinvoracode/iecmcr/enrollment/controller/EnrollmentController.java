package com.quinvoracode.iecmcr.enrollment.controller;

import com.quinvoracode.iecmcr.enrollment.dto.EnrollmentResponse;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Matriculas")
@RestController
@RequestMapping("/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @Operation(summary = "Alumnos matriculados en un salon")
    @GetMapping
    @PreAuthorize("@access.canViewAny('ADMIN_ENROLLMENTS', 'ADMIN_STUDENTS', 'TEACHER_ATTENDANCE')")
    public ResponseEntity<List<EnrollmentResponse>> listBySection(@RequestParam Long sectionId) {
        return ResponseEntity.ok(enrollmentService.listBySection(sectionId));
    }

    @Operation(summary = "Matricula un alumno en un salon")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_ENROLLMENTS')")
    public ResponseEntity<EnrollmentResponse> enroll(@RequestParam Long studentId, @RequestParam Long sectionId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.enroll(studentId, sectionId));
    }

    @Operation(summary = "Traslada a un alumno a otro salon del mismo anio")
    @PatchMapping("/transfer")
    @PreAuthorize("@access.canUpdate('ADMIN_ENROLLMENTS')")
    public ResponseEntity<EnrollmentResponse> transfer(@RequestParam Long studentId, @RequestParam Long sectionId) {
        return ResponseEntity.ok(enrollmentService.transfer(studentId, sectionId));
    }
}
