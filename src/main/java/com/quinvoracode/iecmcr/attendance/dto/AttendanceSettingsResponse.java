package com.quinvoracode.iecmcr.attendance.dto;

public record AttendanceSettingsResponse(
        Long id,
        Long academicYearId,
        Integer academicYear,
        Integer lateToleranceMinutes,
        Integer editWindowMinutes,
        Integer postWindowEditLimit,
        boolean allowBackdatedSessions,
        Integer backdateLimitDays
) {
}
