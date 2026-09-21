package com.quinvoracode.iecmcr.dashboard.dto;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;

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
        List<SectionOccupancyResponse> sectionOccupancy,
        List<AnnouncementResponse> announcements
) {
}
