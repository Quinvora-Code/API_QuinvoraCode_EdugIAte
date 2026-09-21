package com.quinvoracode.iecmcr.schedule.controller;

import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotRequest;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.dto.WeeklyScheduleResponse;
import com.quinvoracode.iecmcr.schedule.service.ScheduleService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Horarios")
@RestController
@RequestMapping("/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @Operation(summary = "Horario semanal de un salon")
    @GetMapping("/sections/{sectionId}")
    public ResponseEntity<WeeklyScheduleResponse> bySection(@PathVariable Long sectionId) {
        return ResponseEntity.ok(scheduleService.bySection(sectionId));
    }

    @Operation(summary = "Horario semanal de un docente")
    @GetMapping("/teachers/{teacherId}")
    @PreAuthorize("@access.canViewAny('ADMIN_SCHEDULES', 'ADMIN_TEACHERS')")
    public ResponseEntity<WeeklyScheduleResponse> byTeacher(@PathVariable Long teacherId,
                                                            @RequestParam(required = false) Long academicYearId) {
        return ResponseEntity.ok(scheduleService.byTeacher(teacherId, academicYearId));
    }

    @Operation(summary = "Horario de dictado del docente autenticado")
    @GetMapping("/me/teacher")
    @PreAuthorize("@access.canView('TEACHER_SCHEDULE')")
    public ResponseEntity<WeeklyScheduleResponse> myTeacherSchedule() {
        return ResponseEntity.ok(scheduleService.forCurrentTeacher());
    }

    @Operation(summary = "Horario del salon del alumno autenticado")
    @GetMapping("/me/student")
    @PreAuthorize("@access.canView('STUDENT_SCHEDULE')")
    public ResponseEntity<WeeklyScheduleResponse> myStudentSchedule() {
        return ResponseEntity.ok(scheduleService.forCurrentStudent());
    }

    @Operation(summary = "Registra un bloque horario")
    @PostMapping("/slots")
    @PreAuthorize("@access.canCreate('ADMIN_SCHEDULES')")
    public ResponseEntity<ScheduleSlotResponse> create(@Valid @RequestBody ScheduleSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.create(request));
    }

    @Operation(summary = "Actualiza un bloque horario")
    @PutMapping("/slots/{slotId}")
    @PreAuthorize("@access.canUpdate('ADMIN_SCHEDULES')")
    public ResponseEntity<ScheduleSlotResponse> update(@PathVariable Long slotId,
                                                       @Valid @RequestBody ScheduleSlotRequest request) {
        return ResponseEntity.ok(scheduleService.update(slotId, request));
    }

    @Operation(summary = "Elimina un bloque horario")
    @DeleteMapping("/slots/{slotId}")
    @PreAuthorize("@access.canDelete('ADMIN_SCHEDULES')")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long slotId) {
        scheduleService.delete(slotId);
        return ResponseEntity.ok(MessageResponse.of("Bloque horario eliminado"));
    }
}
