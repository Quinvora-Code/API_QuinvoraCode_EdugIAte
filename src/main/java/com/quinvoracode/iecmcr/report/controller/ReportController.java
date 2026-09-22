package com.quinvoracode.iecmcr.report.controller;

import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.report.dto.SectionReportResponse;
import com.quinvoracode.iecmcr.report.service.ReportService;
import com.quinvoracode.iecmcr.shared.dto.OptionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Reportes")
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@PreAuthorize("@access.canViewAny('ADMIN_REPORTS', 'TEACHER_REPORTS')")
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "Salones sobre los que el usuario puede generar reportes")
    @GetMapping("/sections")
    public ResponseEntity<List<OptionResponse>> sections() {
        return ResponseEntity.ok(reportService.availableSections());
    }

    @Operation(summary = "Reporte consolidado de asistencia, notas y entregas de un salon")
    @GetMapping("/sections/{sectionId}")
    public ResponseEntity<SectionReportResponse> sectionReport(@PathVariable Long sectionId) {
        return ResponseEntity.ok(reportService.sectionReport(sectionId));
    }

    @Operation(summary = "Alumnos en riesgo u observacion dentro del alcance del usuario")
    @GetMapping("/at-risk")
    public ResponseEntity<List<StudentPerformanceResponse>> atRisk() {
        return ResponseEntity.ok(reportService.studentsAtRisk());
    }
}
