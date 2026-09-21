package com.quinvoracode.iecmcr.academic.controller;

import com.quinvoracode.iecmcr.academic.dto.CourseRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseResponse;
import com.quinvoracode.iecmcr.academic.service.CourseService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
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

@Tag(name = "Cursos")
@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "Busqueda paginada del catalogo de cursos")
    @GetMapping
    public ResponseEntity<PageResponse<CourseResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(courseService.search(search, active, pageable));
    }

    @Operation(summary = "Cursos activos para selectores")
    @GetMapping("/active")
    public ResponseEntity<List<CourseResponse>> listActive() {
        return ResponseEntity.ok(courseService.listActive());
    }

    @Operation(summary = "Detalle de un curso")
    @GetMapping("/{courseId}")
    public ResponseEntity<CourseResponse> get(@PathVariable Long courseId) {
        return ResponseEntity.ok(courseService.get(courseId));
    }

    @Operation(summary = "Registra un curso en el catalogo")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_COURSES')")
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.create(request));
    }

    @Operation(summary = "Actualiza un curso")
    @PutMapping("/{courseId}")
    @PreAuthorize("@access.canUpdate('ADMIN_COURSES')")
    public ResponseEntity<CourseResponse> update(@PathVariable Long courseId,
                                                 @Valid @RequestBody CourseRequest request) {
        return ResponseEntity.ok(courseService.update(courseId, request));
    }

    @Operation(summary = "Activa o desactiva un curso")
    @PatchMapping("/{courseId}/status")
    @PreAuthorize("@access.canUpdate('ADMIN_COURSES')")
    public ResponseEntity<CourseResponse> changeStatus(@PathVariable Long courseId, @RequestParam boolean active) {
        return ResponseEntity.ok(courseService.changeStatus(courseId, active));
    }
}
