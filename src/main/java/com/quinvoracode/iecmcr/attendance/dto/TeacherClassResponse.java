package com.quinvoracode.iecmcr.attendance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record TeacherClassResponse(
        Long scheduleSlotId,
        Long courseAssignmentId,
        Long courseId,
        String courseName,
        Long sectionId,
        String sectionName,
        String gradeName,
        String room,
        String floor,
        LocalDate sessionDate,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        Long attendanceSessionId,
        boolean attendanceTaken,
        String state
) {
}
