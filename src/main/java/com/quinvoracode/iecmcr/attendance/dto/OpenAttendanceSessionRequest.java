package com.quinvoracode.iecmcr.attendance.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record OpenAttendanceSessionRequest(
        @NotNull(message = "La asignacion de curso es obligatoria")
        Long courseAssignmentId,

        Long scheduleSlotId,

        @NotNull(message = "La fecha de la sesion es obligatoria")
        LocalDate sessionDate
) {
}
