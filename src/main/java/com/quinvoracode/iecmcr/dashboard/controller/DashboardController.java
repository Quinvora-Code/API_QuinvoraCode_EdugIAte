package com.quinvoracode.iecmcr.dashboard.controller;

import com.quinvoracode.iecmcr.dashboard.dto.AdminDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.StudentDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.TeacherDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Indicadores personales del alumno autenticado")
    @GetMapping("/student")
    @PreAuthorize("hasRole('ESTUDIANTE') and @access.canView('DASHBOARD')")
    public ResponseEntity<StudentDashboardResponse> student() {
        return ResponseEntity.ok(dashboardService.studentDashboard());
    }

    @Operation(summary = "Indicadores del docente autenticado")
    @GetMapping("/teacher")
    @PreAuthorize("hasRole('DOCENTE') and @access.canView('DASHBOARD')")
    public ResponseEntity<TeacherDashboardResponse> teacher() {
        return ResponseEntity.ok(dashboardService.teacherDashboard());
    }

    @Operation(summary = "Indicadores institucionales para secretaria y direccion")
    @GetMapping("/admin")
    @PreAuthorize("hasAnyRole('SECRETARIA', 'DIRECTOR') and @access.canView('DASHBOARD')")
    public ResponseEntity<AdminDashboardResponse> admin() {
        return ResponseEntity.ok(dashboardService.adminDashboard());
    }
}
