package com.quinvoracode.iecmcr.dashboard.service;

import com.quinvoracode.iecmcr.dashboard.dto.AdminDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.StudentDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.TeacherDashboardResponse;

public interface DashboardService {

    StudentDashboardResponse studentDashboard();

    TeacherDashboardResponse teacherDashboard();

    AdminDashboardResponse adminDashboard();
}
