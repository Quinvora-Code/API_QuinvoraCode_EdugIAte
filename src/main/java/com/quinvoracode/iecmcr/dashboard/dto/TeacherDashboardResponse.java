package com.quinvoracode.iecmcr.dashboard.dto;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.attendance.dto.TeacherClassResponse;

import java.util.List;

public record TeacherDashboardResponse(
        String teacherName,
        Integer academicYear,
        long assignedCourses,
        long assignedSections,
        long totalStudents,
        long publishedAssignments,
        long draftAssignments,
        long submissionsPendingReview,
        long pendingAttendanceSessions,
        List<TeacherClassResponse> todayClasses,
        List<AnnouncementResponse> announcements
) {
}
