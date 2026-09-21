package com.quinvoracode.iecmcr.dashboard.dto;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSummaryResponse;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;

import java.util.List;

public record StudentDashboardResponse(
        String studentName,
        String sectionName,
        Integer academicYear,
        long totalAssignments,
        long pendingAssignments,
        long submittedAssignments,
        long missingAssignments,
        AttendanceSummaryResponse attendance,
        long approvedCount,
        long failedCount,
        Double averageScore,
        List<ScheduleSlotResponse> todayClasses,
        List<AssignmentResponse> upcomingAssignments,
        List<AnnouncementResponse> announcements
) {
}
