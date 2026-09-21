package com.quinvoracode.iecmcr.attendance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public record StudentAttendanceItemResponse(
        Long recordId,
        Long courseAssignmentId,
        String courseName,
        LocalDate sessionDate,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        AttendanceStatus status,
        Integer minutesLate,
        String remarks
) {
}
