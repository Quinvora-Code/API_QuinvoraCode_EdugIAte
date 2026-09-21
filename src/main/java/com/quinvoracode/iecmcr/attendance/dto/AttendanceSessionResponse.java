package com.quinvoracode.iecmcr.attendance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public record AttendanceSessionResponse(
        Long id,
        Long courseAssignmentId,
        Long courseId,
        String courseName,
        Long sectionId,
        String sectionName,
        String gradeName,
        LocalDate sessionDate,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        AttendanceSessionStatus status,
        String takenByName,
        OffsetDateTime takenAt,
        boolean editable,
        boolean withinLiveWindow,
        Integer remainingEdits,
        OffsetDateTime editWindowEndsAt,
        AttendanceSummaryResponse summary,
        List<AttendanceRecordResponse> records
) {
}
