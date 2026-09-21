package com.quinvoracode.iecmcr.attendance.service;

import com.quinvoracode.iecmcr.attendance.dto.AttendanceSessionResponse;
import com.quinvoracode.iecmcr.attendance.dto.OpenAttendanceSessionRequest;
import com.quinvoracode.iecmcr.attendance.dto.SaveAttendanceRequest;
import com.quinvoracode.iecmcr.attendance.dto.StudentAttendanceResponse;
import com.quinvoracode.iecmcr.attendance.dto.TeacherClassResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    List<TeacherClassResponse> classesOfDay(Long teacherId, LocalDate date);

    List<TeacherClassResponse> myClassesOfDay(LocalDate date);

    AttendanceSessionResponse openSession(OpenAttendanceSessionRequest request);

    AttendanceSessionResponse getSession(Long sessionId);

    AttendanceSessionResponse saveAttendance(Long sessionId, SaveAttendanceRequest request);

    PageResponse<AttendanceSessionResponse> history(Long courseAssignmentId, LocalDate from, LocalDate to,
                                                    Pageable pageable);

    StudentAttendanceResponse studentAttendance(Long studentId, Long courseAssignmentId, LocalDate from, LocalDate to);

    StudentAttendanceResponse myAttendance(Long courseAssignmentId, LocalDate from, LocalDate to);

    long pendingSessionsToday(Long teacherId);
}
