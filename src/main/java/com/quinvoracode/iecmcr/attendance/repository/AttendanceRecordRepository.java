package com.quinvoracode.iecmcr.attendance.repository;

import com.quinvoracode.iecmcr.attendance.entity.AttendanceRecord;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    @Query("""
            SELECT r FROM AttendanceRecord r
            JOIN FETCH r.student s JOIN FETCH s.person
            WHERE r.attendanceSession.id = :sessionId
            ORDER BY s.person.paternalSurname ASC, s.person.maternalSurname ASC, s.person.firstName ASC
            """)
    List<AttendanceRecord> findBySessionId(Long sessionId);

    /** Registros de varias sesiones en una sola consulta (historial paginado). */
    @Query("""
            SELECT r FROM AttendanceRecord r
            JOIN FETCH r.student s JOIN FETCH s.person
            WHERE r.attendanceSession.id IN :sessionIds
            ORDER BY s.person.paternalSurname ASC, s.person.maternalSurname ASC, s.person.firstName ASC
            """)
    List<AttendanceRecord> findBySessionIdIn(Collection<Long> sessionIds);

    @Query("SELECT r.student.id FROM AttendanceRecord r WHERE r.attendanceSession.id = :sessionId")
    List<Long> findStudentIdsBySessionId(Long sessionId);

    Optional<AttendanceRecord> findByAttendanceSessionIdAndStudentId(Long sessionId, Long studentId);

    @Query("""
            SELECT r FROM AttendanceRecord r
            JOIN FETCH r.attendanceSession s
            JOIN FETCH s.courseAssignment ca
            JOIN FETCH ca.course
            WHERE r.student.id = :studentId
              AND s.status <> com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus.OPEN
              AND (:courseAssignmentId IS NULL OR ca.id = :courseAssignmentId)
              AND (:from IS NULL OR s.sessionDate >= :from)
              AND (:to IS NULL OR s.sessionDate <= :to)
            ORDER BY s.sessionDate DESC, s.startTime DESC
            """)
    List<AttendanceRecord> findByStudent(Long studentId, Long courseAssignmentId, LocalDate from, LocalDate to);

    @Query("""
            SELECT r.status, COUNT(r) FROM AttendanceRecord r
            WHERE r.student.id = :studentId
              AND r.attendanceSession.status <> com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus.OPEN
              AND r.attendanceSession.courseAssignment.section.academicYear.id = :academicYearId
            GROUP BY r.status
            """)
    List<Object[]> summarizeByStudent(Long studentId, Long academicYearId);

    @Query("""
            SELECT r.status, COUNT(r) FROM AttendanceRecord r
            WHERE r.attendanceSession.courseAssignment.id = :courseAssignmentId
              AND r.attendanceSession.status <> com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus.OPEN
            GROUP BY r.status
            """)
    List<Object[]> summarizeByCourseAssignment(Long courseAssignmentId);

    long countByStudentIdAndStatus(Long studentId, AttendanceStatus status);
}
