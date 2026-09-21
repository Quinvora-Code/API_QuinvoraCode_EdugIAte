package com.quinvoracode.iecmcr.attendance.controller;

import com.quinvoracode.iecmcr.attendance.dto.AttendanceSessionResponse;
import com.quinvoracode.iecmcr.attendance.dto.OpenAttendanceSessionRequest;
import com.quinvoracode.iecmcr.attendance.dto.SaveAttendanceRequest;
import com.quinvoracode.iecmcr.attendance.dto.StudentAttendanceResponse;
import com.quinvoracode.iecmcr.attendance.dto.TeacherClassResponse;
import com.quinvoracode.iecmcr.attendance.service.AttendanceService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Asistencias")
@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "Clases del docente autenticado para un dia")
    @GetMapping("/my-classes")
    @PreAuthorize("@access.canView('TEACHER_ATTENDANCE')")
    public ResponseEntity<List<TeacherClassResponse>> myClasses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.myClassesOfDay(date));
    }

    @Operation(summary = "Abre o recupera la sesion de asistencia de una clase")
    @PostMapping("/sessions")
    @PreAuthorize("@access.canCreate('TEACHER_ATTENDANCE')")
    public ResponseEntity<AttendanceSessionResponse> openSession(
            @Valid @RequestBody OpenAttendanceSessionRequest request) {
        return ResponseEntity.ok(attendanceService.openSession(request));
    }

    @Operation(summary = "Detalle de una sesion de asistencia")
    @GetMapping("/sessions/{sessionId}")
    @PreAuthorize("@access.canViewAny('TEACHER_ATTENDANCE', 'ADMIN_REPORTS')")
    public ResponseEntity<AttendanceSessionResponse> getSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(attendanceService.getSession(sessionId));
    }

    @Operation(summary = "Registra o modifica las asistencias de una sesion")
    @PutMapping("/sessions/{sessionId}")
    @PreAuthorize("@access.canUpdate('TEACHER_ATTENDANCE')")
    public ResponseEntity<AttendanceSessionResponse> saveAttendance(@PathVariable Long sessionId,
                                                                    @Valid @RequestBody SaveAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.saveAttendance(sessionId, request));
    }

    @Operation(summary = "Historial de sesiones de asistencia de un curso")
    @GetMapping("/sessions")
    @PreAuthorize("@access.canViewAny('TEACHER_ATTENDANCE', 'ADMIN_REPORTS')")
    public ResponseEntity<PageResponse<AttendanceSessionResponse>> history(
            @RequestParam Long courseAssignmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = "sessionDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(attendanceService.history(courseAssignmentId, from, to, pageable));
    }

    @Operation(summary = "Asistencias del alumno autenticado")
    @GetMapping("/me")
    @PreAuthorize("@access.canView('STUDENT_ATTENDANCE')")
    public ResponseEntity<StudentAttendanceResponse> myAttendance(
            @RequestParam(required = false) Long courseAssignmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.myAttendance(courseAssignmentId, from, to));
    }

    @Operation(summary = "Asistencias de un alumno especifico")
    @GetMapping("/students/{studentId}")
    @PreAuthorize("@access.canViewAny('ADMIN_STUDENTS', 'ADMIN_REPORTS', 'TEACHER_ATTENDANCE')")
    public ResponseEntity<StudentAttendanceResponse> studentAttendance(
            @PathVariable Long studentId,
            @RequestParam(required = false) Long courseAssignmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.studentAttendance(studentId, courseAssignmentId, from, to));
    }
}
