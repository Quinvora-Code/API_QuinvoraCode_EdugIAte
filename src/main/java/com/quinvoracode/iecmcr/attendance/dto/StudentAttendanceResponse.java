package com.quinvoracode.iecmcr.attendance.dto;

import java.util.List;

public record StudentAttendanceResponse(
        Long studentId,
        String studentName,
        AttendanceSummaryResponse summary,
        List<StudentAttendanceItemResponse> records
) {
}
