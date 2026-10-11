package com.quinvoracode.iecmcr.attendance.repository;

import com.quinvoracode.iecmcr.attendance.entity.AttendanceSession;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    /** Bloqueo de la sesion mientras se guarda: serializa dos guardados simultaneos del mismo docente. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AttendanceSession s WHERE s.id = :id")
    Optional<AttendanceSession> lockById(Long id);

    Optional<AttendanceSession> findByCourseAssignmentIdAndSessionDateAndStartTime(
            Long courseAssignmentId, LocalDate sessionDate, LocalTime startTime);

    @Query("""
            SELECT s FROM AttendanceSession s
            JOIN FETCH s.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section sec JOIN FETCH sec.grade
            WHERE s.id = :id
            """)
    Optional<AttendanceSession> findDetailedById(Long id);

    @Query("""
            SELECT s FROM AttendanceSession s
            JOIN FETCH s.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section sec JOIN FETCH sec.grade
            WHERE ca.teacher.id = :teacherId AND s.sessionDate = :date
            ORDER BY s.startTime ASC
            """)
    List<AttendanceSession> findByTeacherAndDate(Long teacherId, LocalDate date);

    @Query("""
            SELECT s FROM AttendanceSession s
            JOIN FETCH s.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section sec JOIN FETCH sec.grade
            WHERE ca.id = :courseAssignmentId
              AND (:from IS NULL OR s.sessionDate >= :from)
              AND (:to IS NULL OR s.sessionDate <= :to)
            """)
    Page<AttendanceSession> findByCourseAssignment(Long courseAssignmentId, LocalDate from, LocalDate to, Pageable pageable);

    long countByCourseAssignmentTeacherIdAndSessionDateAndStatus(Long teacherId, LocalDate date, AttendanceSessionStatus status);
}
