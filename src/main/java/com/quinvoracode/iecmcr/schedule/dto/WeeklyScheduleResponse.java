package com.quinvoracode.iecmcr.schedule.dto;

import java.util.List;

public record WeeklyScheduleResponse(
        Long sectionId,
        String sectionName,
        Long teacherId,
        String teacherName,
        Integer academicYear,
        List<ScheduleDayResponse> days
) {
}
