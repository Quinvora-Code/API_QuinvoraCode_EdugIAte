package com.quinvoracode.iecmcr.schedule.dto;

import java.time.DayOfWeek;
import java.util.List;

public record ScheduleDayResponse(DayOfWeek dayOfWeek, String label, List<ScheduleSlotResponse> slots) {
}
