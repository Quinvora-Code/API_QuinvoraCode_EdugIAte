package com.quinvoracode.iecmcr.attendance.dto;

import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;

import java.time.OffsetDateTime;

public record AttendanceRecordResponse(
        Long id,
        Long studentId,
        String studentCode,
        String studentName,
        AttendanceStatus status,
        String remarks,
        Integer minutesLate,
        OffsetDateTime markedAt
) {
}
