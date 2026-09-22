package com.quinvoracode.iecmcr.dashboard.dto;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.audit.dto.AuditLogResponse;

import java.util.List;

public record AdminDashboardResponse(
        Integer academicYear,
        String academicYearStatus,
        long activeStudents,
        long inactiveStudents,
        long activeTeachers,
        long sections,
        long activeCourses,
        long enrollments,
        long publishedAnnouncements,
        long usersTotal,
        Double averageScore,
        long atRiskCount,
        long watchCount,
        AttendanceOverviewResponse attendanceOverview,
        SubmissionOverviewResponse submissionOverview,
        List<ChartPoint> attendanceTrend,
        List<ChartPoint> attendanceByGrade,
        List<ChartPoint> enrollmentByGrade,
        List<ChartPoint> genderDistribution,
        List<ChartPoint> gradeBands,
        List<ChartPoint> teacherWorkload,
        List<SectionOccupancyResponse> sectionOccupancy,
        List<StudentPerformanceResponse> studentsAtRisk,
        List<AuditLogResponse> recentActivity,
        List<AnnouncementResponse> announcements
) {
}
