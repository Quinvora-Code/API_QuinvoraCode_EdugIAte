package com.quinvoracode.iecmcr.schedule.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record ScheduleSlotResponse(
        Long id,
        Long courseAssignmentId,
        Long courseId,
        String courseCode,
        String courseName,
        Long sectionId,
        String sectionName,
        Long gradeId,
        String gradeName,
        Long teacherId,
        String teacherName,
        DayOfWeek dayOfWeek,
        String dayLabel,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String room,
        String floor
) {
}
