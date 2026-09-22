package com.quinvoracode.iecmcr.dashboard.dto;

public record AttendanceOverviewResponse(
        Double todayRate,
        Double thisWeekRate,
        Double lastWeekRate,
        Double weekDelta,
        long sessionsScheduledToday,
        long sessionsTakenToday
) {
}
