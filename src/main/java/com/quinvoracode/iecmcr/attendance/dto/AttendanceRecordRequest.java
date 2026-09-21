package com.quinvoracode.iecmcr.attendance.dto;

import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceRecordRequest(
        @NotNull(message = "El alumno es obligatorio")
        Long studentId,

        @NotNull(message = "El estado de asistencia es obligatorio")
        AttendanceStatus status,

        @Size(max = 255)
        String remarks,

        @Min(value = 0, message = "Los minutos de tardanza no pueden ser negativos")
        @Max(value = 600, message = "Los minutos de tardanza exceden el maximo")
        Integer minutesLate
) {
}
