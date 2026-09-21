package com.quinvoracode.iecmcr.attendance.mapper;

import com.quinvoracode.iecmcr.attendance.dto.AttendanceRecordResponse;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSessionResponse;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsResponse;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSummaryResponse;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceRecord;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSession;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
public class AttendanceMapper {

    public AttendanceSettingsResponse toResponse(AttendanceSettings settings) {
        return new AttendanceSettingsResponse(
                settings.getId(),
                settings.getAcademicYear().getId(),
                settings.getAcademicYear().getYear(),
                settings.getLateToleranceMinutes(),
                settings.getEditWindowMinutes(),
                settings.getPostWindowEditLimit(),
                settings.isAllowBackdatedSessions(),
                settings.getBackdateLimitDays());
    }

    public AttendanceRecordResponse toResponse(AttendanceRecord record) {
        return new AttendanceRecordResponse(
                record.getId(),
                record.getStudent().getId(),
                record.getStudent().getStudentCode(),
                record.getStudent().getPerson().getListingName(),
                record.getStatus(),
                record.getRemarks(),
                record.getMinutesLate(),
                record.getMarkedAt());
    }

    public AttendanceSessionResponse toResponse(AttendanceSession session,
                                                List<AttendanceRecord> records,
                                                boolean editable,
                                                boolean withinLiveWindow,
                                                Integer remainingEdits,
                                                OffsetDateTime editWindowEndsAt) {
        return new AttendanceSessionResponse(
                session.getId(),
                session.getCourseAssignment().getId(),
                session.getCourseAssignment().getCourse().getId(),
                session.getCourseAssignment().getCourse().getName(),
                session.getCourseAssignment().getSection().getId(),
                session.getCourseAssignment().getSection().getDisplayName(),
                session.getCourseAssignment().getSection().getGrade().getName(),
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime(),
                session.getStatus(),
                session.getTakenBy() == null ? null : session.getTakenBy().getPerson().getFullName(),
                session.getTakenAt(),
                editable,
                withinLiveWindow,
                remainingEdits,
                editWindowEndsAt,
                summarize(records),
                records.stream().map(this::toResponse).toList());
    }

    public AttendanceSummaryResponse summarize(List<AttendanceRecord> records) {
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        long justified = records.stream().filter(r -> r.getStatus() == AttendanceStatus.JUSTIFIED).count();
        return AttendanceSummaryResponse.of(present, late, absent, justified);
    }
}
