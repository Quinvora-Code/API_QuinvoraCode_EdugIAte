package com.quinvoracode.iecmcr.academic.controller;

import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodResponse;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearResponse;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Anios academicos")
@RestController
@RequestMapping("/academic-years")
@RequiredArgsConstructor
public class AcademicYearController {

    private final AcademicYearService academicYearService;

    @Operation(summary = "Lista los anios academicos registrados")
    @GetMapping
    public ResponseEntity<List<AcademicYearResponse>> list() {
        return ResponseEntity.ok(academicYearService.list());
    }

    @Operation(summary = "Anio academico activo con sus periodos")
    @GetMapping("/active")
    public ResponseEntity<AcademicYearResponse> active() {
        return ResponseEntity.ok(academicYearService.getActive());
    }

    @Operation(summary = "Detalle de un anio academico")
    @GetMapping("/{academicYearId}")
    public ResponseEntity<AcademicYearResponse> get(@PathVariable Long academicYearId) {
        return ResponseEntity.ok(academicYearService.get(academicYearId));
    }

    @Operation(summary = "Registra un anio academico")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicYearResponse> create(@Valid @RequestBody AcademicYearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicYearService.create(request));
    }

    @Operation(summary = "Actualiza un anio academico")
    @PutMapping("/{academicYearId}")
    @PreAuthorize("@access.canUpdate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicYearResponse> update(@PathVariable Long academicYearId,
                                                       @Valid @RequestBody AcademicYearRequest request) {
        return ResponseEntity.ok(academicYearService.update(academicYearId, request));
    }

    @Operation(summary = "Activa un anio academico y cierra el anterior")
    @PatchMapping("/{academicYearId}/activate")
    @PreAuthorize("@access.canUpdate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicYearResponse> activate(@PathVariable Long academicYearId) {
        return ResponseEntity.ok(academicYearService.activate(academicYearId));
    }

    @Operation(summary = "Cierra un anio academico")
    @PatchMapping("/{academicYearId}/close")
    @PreAuthorize("@access.canUpdate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicYearResponse> close(@PathVariable Long academicYearId) {
        return ResponseEntity.ok(academicYearService.close(academicYearId));
    }

    @Operation(summary = "Agrega un periodo (bimestre o trimestre) al anio academico")
    @PostMapping("/{academicYearId}/periods")
    @PreAuthorize("@access.canCreate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicPeriodResponse> addPeriod(@PathVariable Long academicYearId,
                                                            @Valid @RequestBody AcademicPeriodRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicYearService.addPeriod(academicYearId, request));
    }

    @Operation(summary = "Actualiza un periodo academico")
    @PutMapping("/periods/{periodId}")
    @PreAuthorize("@access.canUpdate('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<AcademicPeriodResponse> updatePeriod(@PathVariable Long periodId,
                                                               @Valid @RequestBody AcademicPeriodRequest request) {
        return ResponseEntity.ok(academicYearService.updatePeriod(periodId, request));
    }

    @Operation(summary = "Elimina un periodo academico")
    @DeleteMapping("/periods/{periodId}")
    @PreAuthorize("@access.canDelete('ADMIN_ACADEMIC_YEARS')")
    public ResponseEntity<MessageResponse> deletePeriod(@PathVariable Long periodId) {
        academicYearService.deletePeriod(periodId);
        return ResponseEntity.ok(MessageResponse.of("Periodo eliminado"));
    }
}
