package com.quinvoracode.iecmcr.attendance.controller;

import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsRequest;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsResponse;
import com.quinvoracode.iecmcr.attendance.service.AttendanceSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Configuracion de asistencias")
@RestController
@RequestMapping("/attendance-settings")
@RequiredArgsConstructor
public class AttendanceSettingsController {

    private final AttendanceSettingsService attendanceSettingsService;

    @Operation(summary = "Configuracion vigente del anio academico activo")
    @GetMapping("/active")
    public ResponseEntity<AttendanceSettingsResponse> active() {
        return ResponseEntity.ok(attendanceSettingsService.getForActiveYear());
    }

    @Operation(summary = "Configuracion de asistencias de un anio academico")
    @GetMapping("/{academicYearId}")
    @PreAuthorize("@access.canView('ADMIN_ATTENDANCE_SETTINGS')")
    public ResponseEntity<AttendanceSettingsResponse> get(@PathVariable Long academicYearId) {
        return ResponseEntity.ok(attendanceSettingsService.get(academicYearId));
    }

    @Operation(summary = "Actualiza la ventana y el limite de ediciones de asistencia")
    @PutMapping("/{academicYearId}")
    @PreAuthorize("@access.canUpdate('ADMIN_ATTENDANCE_SETTINGS')")
    public ResponseEntity<AttendanceSettingsResponse> update(@PathVariable Long academicYearId,
                                                             @Valid @RequestBody AttendanceSettingsRequest request) {
        return ResponseEntity.ok(attendanceSettingsService.update(academicYearId, request));
    }
}
