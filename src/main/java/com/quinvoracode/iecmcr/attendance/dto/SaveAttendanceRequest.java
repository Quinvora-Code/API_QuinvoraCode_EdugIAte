package com.quinvoracode.iecmcr.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveAttendanceRequest(
        @NotEmpty(message = "Debe enviar al menos un registro de asistencia")
        @Valid
        List<AttendanceRecordRequest> records,

        @Size(max = 255)
        String reason
) {
}
