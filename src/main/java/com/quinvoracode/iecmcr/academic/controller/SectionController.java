package com.quinvoracode.iecmcr.academic.controller;

import com.quinvoracode.iecmcr.academic.dto.CourseAssignmentResponse;
import com.quinvoracode.iecmcr.academic.dto.SectionRequest;
import com.quinvoracode.iecmcr.academic.dto.SectionResponse;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.academic.service.SectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

@Tag(name = "Salones")
@RestController
@RequestMapping("/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;
    private final CourseAssignmentService courseAssignmentService;

    @Operation(summary = "Salones de un anio academico")
    @GetMapping
    public ResponseEntity<List<SectionResponse>> list(@RequestParam(required = false) Long academicYearId,
                                                      @RequestParam(defaultValue = "true") boolean onlyActive) {
        if (academicYearId == null) {
            return ResponseEntity.ok(sectionService.listByActiveYear());
        }
        return ResponseEntity.ok(sectionService.listByAcademicYear(academicYearId, onlyActive));
    }

    @Operation(summary = "Detalle de un salon")
    @GetMapping("/{sectionId}")
    public ResponseEntity<SectionResponse> get(@PathVariable Long sectionId) {
        return ResponseEntity.ok(sectionService.get(sectionId));
    }

    @Operation(summary = "Cursos asignados a un salon")
    @GetMapping("/{sectionId}/course-assignments")
    public ResponseEntity<List<CourseAssignmentResponse>> courseAssignments(@PathVariable Long sectionId) {
        return ResponseEntity.ok(courseAssignmentService.listBySection(sectionId));
    }

    @Operation(summary = "Registra un salon")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_SECTIONS')")
    public ResponseEntity<SectionResponse> create(@Valid @RequestBody SectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sectionService.create(request));
    }

    @Operation(summary = "Actualiza un salon")
    @PutMapping("/{sectionId}")
    @PreAuthorize("@access.canUpdate('ADMIN_SECTIONS')")
    public ResponseEntity<SectionResponse> update(@PathVariable Long sectionId,
                                                  @Valid @RequestBody SectionRequest request) {
        return ResponseEntity.ok(sectionService.update(sectionId, request));
    }

    @Operation(summary = "Activa o desactiva un salon")
    @PatchMapping("/{sectionId}/status")
    @PreAuthorize("@access.canUpdate('ADMIN_SECTIONS')")
    public ResponseEntity<SectionResponse> changeStatus(@PathVariable Long sectionId, @RequestParam boolean active) {
        return ResponseEntity.ok(sectionService.changeStatus(sectionId, active));
    }
}
