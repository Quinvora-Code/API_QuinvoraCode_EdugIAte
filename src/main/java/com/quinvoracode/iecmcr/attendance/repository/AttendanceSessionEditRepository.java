package com.quinvoracode.iecmcr.attendance.repository;

import com.quinvoracode.iecmcr.attendance.entity.AttendanceSessionEdit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttendanceSessionEditRepository extends JpaRepository<AttendanceSessionEdit, Long> {

    List<AttendanceSessionEdit> findByAttendanceSessionIdOrderByCreatedAtDesc(Long attendanceSessionId);
}
