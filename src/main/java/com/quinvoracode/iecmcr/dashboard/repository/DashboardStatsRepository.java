package com.quinvoracode.iecmcr.dashboard.repository;

import com.quinvoracode.iecmcr.attendance.entity.AttendanceRecord;
import com.quinvoracode.iecmcr.dashboard.repository.projection.AssignmentProgressView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.AttendanceTotalsView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.LabelValueView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.StudentPerformanceView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.StudentSubmissionTotalsView;
import com.quinvoracode.iecmcr.dashboard.repository.projection.SubmissionTotalsView;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@org.springframework.stereotype.Repository
public interface DashboardStatsRepository extends Repository<AttendanceRecord, Long> {

    /**
     * Contadores de trabajos del alumno en el anio indicado, en una sola consulta. Antes eran tres consultas
     * y no filtraban por anio, asi que un alumno promovido veia mezclados los trabajos del anio anterior.
     */
    @Query(value = """
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(CASE WHEN s.status = 'PENDING' THEN 1 ELSE 0 END), 0) AS pending,
                   COALESCE(SUM(CASE WHEN s.status IN ('SUBMITTED', 'GRADED', 'RETURNED') THEN 1 ELSE 0 END), 0) AS submitted,
                   COALESCE(SUM(CASE WHEN s.status = 'MISSING' THEN 1 ELSE 0 END), 0) AS missing,
                   COALESCE(SUM(CASE WHEN s.status IN ('GRADED', 'RETURNED')
                                      AND s.score >= a.max_score * 0.55 THEN 1 ELSE 0 END), 0) AS approved,
                   COALESCE(SUM(CASE WHEN s.status IN ('GRADED', 'RETURNED')
                                      AND s.score < a.max_score * 0.55 THEN 1 ELSE 0 END), 0) AS failed
            FROM submissions s
            JOIN assignments a ON a.id = s.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE s.student_id = :studentId
              AND sec.academic_year_id = :yearId
              AND a.status IN ('PUBLISHED', 'CLOSED')
            """, nativeQuery = true)
    StudentSubmissionTotalsView studentSubmissionTotals(Long studentId, Long yearId);

    @Query(value = """
            SELECT to_char(date_trunc('week', s.session_date), 'YYYY-MM-DD') AS label,
                   ROUND(100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END)
                         / COUNT(*), 1) AS value
            FROM attendance_records r
            JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
            WHERE r.student_id = :studentId AND s.session_date >= :from
            GROUP BY date_trunc('week', s.session_date)
            ORDER BY date_trunc('week', s.session_date)
            """, nativeQuery = true)
    List<LabelValueView> studentWeeklyAttendance(Long studentId, LocalDate from);

    @Query(value = """
            SELECT c.name AS label, ROUND(AVG(sub.score * 20.0 / a.max_score), 2) AS value
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN courses c ON c.id = ca.course_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sub.student_id = :studentId AND sub.score IS NOT NULL AND sec.academic_year_id = :yearId
            GROUP BY c.name
            ORDER BY c.name
            """, nativeQuery = true)
    List<LabelValueView> studentCourseAverages(Long studentId, Long yearId);

    @Query(value = """
            SELECT CASE WHEN sub.score * 20.0 / a.max_score >= 18 THEN 'AD'
                        WHEN sub.score * 20.0 / a.max_score >= 14 THEN 'A'
                        WHEN sub.score * 20.0 / a.max_score >= 11 THEN 'B'
                        ELSE 'C' END AS label,
                   COUNT(*) AS value
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sub.score IS NOT NULL AND sec.academic_year_id = :yearId AND sub.student_id = :studentId
            GROUP BY 1
            """, nativeQuery = true)
    List<LabelValueView> studentGradeBands(Long studentId, Long yearId);

    @Query(value = """
            SELECT g.name || ' ' || sec.name AS label,
                   ROUND(100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END)
                         / NULLIF(COUNT(r.id), 0), 1) AS value
            FROM course_assignments ca
            JOIN sections sec ON sec.id = ca.section_id
            JOIN grades g ON g.id = sec.grade_id
            LEFT JOIN attendance_sessions s ON s.course_assignment_id = ca.id AND s.status <> 'OPEN'
            LEFT JOIN attendance_records r ON r.attendance_session_id = s.id
            WHERE ca.teacher_id = :teacherId AND ca.active = TRUE AND sec.academic_year_id = :yearId
            GROUP BY g.ordinal, g.name, sec.name
            ORDER BY g.ordinal, sec.name
            """, nativeQuery = true)
    List<LabelValueView> teacherSectionAttendance(Long teacherId, Long yearId);

    @Query(value = """
            SELECT to_char(s.session_date, 'YYYY-MM-DD') AS label,
                   ROUND(100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END)
                         / COUNT(*), 1) AS value
            FROM attendance_records r
            JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
            JOIN course_assignments ca ON ca.id = s.course_assignment_id
            WHERE ca.teacher_id = :teacherId AND s.session_date >= :from
            GROUP BY s.session_date
            ORDER BY s.session_date
            """, nativeQuery = true)
    List<LabelValueView> teacherDailyAttendance(Long teacherId, LocalDate from);

    @Query(value = """
            SELECT COUNT(r.id) AS total,
                   COALESCE(SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END), 0) AS attended
            FROM attendance_records r
            JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
            JOIN course_assignments ca ON ca.id = s.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE ca.teacher_id = :teacherId AND sec.academic_year_id = :yearId
            """, nativeQuery = true)
    AttendanceTotalsView teacherAttendanceTotals(Long teacherId, Long yearId);

    @Query(value = """
            SELECT CASE WHEN sub.score * 20.0 / a.max_score >= 18 THEN 'AD'
                        WHEN sub.score * 20.0 / a.max_score >= 14 THEN 'A'
                        WHEN sub.score * 20.0 / a.max_score >= 11 THEN 'B'
                        ELSE 'C' END AS label,
                   COUNT(*) AS value
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sub.score IS NOT NULL AND sec.academic_year_id = :yearId AND ca.teacher_id = :teacherId
            GROUP BY 1
            """, nativeQuery = true)
    List<LabelValueView> teacherGradeBands(Long teacherId, Long yearId);

    @Query(value = """
            SELECT CASE WHEN sub.score * 20.0 / a.max_score >= 18 THEN 'AD'
                        WHEN sub.score * 20.0 / a.max_score >= 14 THEN 'A'
                        WHEN sub.score * 20.0 / a.max_score >= 11 THEN 'B'
                        ELSE 'C' END AS label,
                   COUNT(*) AS value
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sub.score IS NOT NULL AND sec.academic_year_id = :yearId
            GROUP BY 1
            """, nativeQuery = true)
    List<LabelValueView> institutionGradeBands(Long yearId);

    @Query(value = """
            SELECT ROUND(AVG(sub.score * 20.0 / a.max_score), 2)
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sub.score IS NOT NULL AND sec.academic_year_id = :yearId AND ca.teacher_id = :teacherId
            """, nativeQuery = true)
    Double teacherAverageScore(Long teacherId, Long yearId);

    @Query(value = """
            SELECT a.title AS label, c.name AS course,
                   COALESCE(SUM(CASE WHEN sub.status IN ('SUBMITTED', 'GRADED', 'RETURNED') THEN 1 ELSE 0 END), 0) AS submitted,
                   COALESCE(SUM(CASE WHEN sub.status IN ('GRADED', 'RETURNED') THEN 1 ELSE 0 END), 0) AS graded,
                   COALESCE(SUM(CASE WHEN sub.status IN ('PENDING', 'MISSING') THEN 1 ELSE 0 END), 0) AS pending
            FROM assignments a
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN courses c ON c.id = ca.course_id
            JOIN sections sec ON sec.id = ca.section_id
            LEFT JOIN submissions sub ON sub.assignment_id = a.id
            WHERE ca.teacher_id = :teacherId AND sec.academic_year_id = :yearId
              AND a.status IN ('PUBLISHED', 'CLOSED')
            GROUP BY a.id, a.title, c.name, a.due_date
            ORDER BY a.due_date DESC
            LIMIT 6
            """, nativeQuery = true)
    List<AssignmentProgressView> teacherAssignmentProgress(Long teacherId, Long yearId);

    @Query(value = """
            SELECT g.name AS label, COUNT(e.id) AS value
            FROM grades g
            LEFT JOIN sections sec ON sec.grade_id = g.id AND sec.academic_year_id = :yearId
            LEFT JOIN enrollments e ON e.section_id = sec.id AND e.status = 'ACTIVE'
            WHERE g.active = TRUE
            GROUP BY g.ordinal, g.name
            ORDER BY g.ordinal
            """, nativeQuery = true)
    List<LabelValueView> enrollmentByGrade(Long yearId);

    @Query(value = """
            SELECT COALESCE(p.gender, 'SIN_DATO') AS label, COUNT(*) AS value
            FROM enrollments e
            JOIN students st ON st.id = e.student_id
            JOIN persons p ON p.id = st.person_id
            WHERE e.academic_year_id = :yearId AND e.status = 'ACTIVE'
            GROUP BY COALESCE(p.gender, 'SIN_DATO')
            ORDER BY value DESC
            """, nativeQuery = true)
    List<LabelValueView> genderDistribution(Long yearId);

    @Query(value = """
            SELECT to_char(s.session_date, 'YYYY-MM-DD') AS label,
                   ROUND(100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END)
                         / COUNT(*), 1) AS value
            FROM attendance_records r
            JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
            JOIN course_assignments ca ON ca.id = s.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sec.academic_year_id = :yearId AND s.session_date >= :from
            GROUP BY s.session_date
            ORDER BY s.session_date
            """, nativeQuery = true)
    List<LabelValueView> institutionDailyAttendance(Long yearId, LocalDate from);

    @Query(value = """
            SELECT g.name AS label,
                   ROUND(100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END)
                         / NULLIF(COUNT(r.id), 0), 1) AS value
            FROM grades g
            LEFT JOIN sections sec ON sec.grade_id = g.id AND sec.academic_year_id = :yearId
            LEFT JOIN course_assignments ca ON ca.section_id = sec.id
            LEFT JOIN attendance_sessions s ON s.course_assignment_id = ca.id AND s.status <> 'OPEN'
            LEFT JOIN attendance_records r ON r.attendance_session_id = s.id
            WHERE g.active = TRUE
            GROUP BY g.ordinal, g.name
            ORDER BY g.ordinal
            """, nativeQuery = true)
    List<LabelValueView> attendanceByGrade(Long yearId);

    @Query(value = """
            SELECT p.first_name || ' ' || p.paternal_surname AS label, SUM(ca.weekly_hours) AS value
            FROM course_assignments ca
            JOIN teachers t ON t.id = ca.teacher_id
            JOIN persons p ON p.id = t.person_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE ca.active = TRUE AND sec.academic_year_id = :yearId
            GROUP BY p.first_name, p.paternal_surname
            ORDER BY value DESC
            LIMIT 10
            """, nativeQuery = true)
    List<LabelValueView> teacherWorkload(Long yearId);

    @Query(value = """
            SELECT COUNT(sub.id) AS total,
                   COALESCE(SUM(CASE WHEN sub.status IN ('SUBMITTED', 'GRADED', 'RETURNED') THEN 1 ELSE 0 END), 0) AS delivered,
                   COALESCE(SUM(CASE WHEN sub.status IN ('GRADED', 'RETURNED') THEN 1 ELSE 0 END), 0) AS graded
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sec.academic_year_id = :yearId AND a.status IN ('PUBLISHED', 'CLOSED')
            """, nativeQuery = true)
    SubmissionTotalsView submissionTotals(Long yearId);

    @Query(value = """
            SELECT COUNT(r.id) AS total,
                   COALESCE(SUM(CASE WHEN r.status IN ('PRESENT', 'LATE', 'JUSTIFIED') THEN 1 ELSE 0 END), 0) AS attended
            FROM attendance_records r
            JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
            JOIN course_assignments ca ON ca.id = s.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sec.academic_year_id = :yearId AND s.session_date BETWEEN :from AND :to
            """, nativeQuery = true)
    AttendanceTotalsView institutionAttendanceBetween(Long yearId, LocalDate from, LocalDate to);

    @Query(value = """
            SELECT COUNT(*)
            FROM schedule_slots sl
            JOIN course_assignments ca ON ca.id = sl.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sl.active = TRUE AND ca.active = TRUE AND sec.academic_year_id = :yearId
              AND sl.day_of_week = :dayOfWeek
            """, nativeQuery = true)
    long scheduledSlotsOn(Long yearId, String dayOfWeek);

    @Query(value = """
            SELECT COUNT(*)
            FROM attendance_sessions s
            JOIN course_assignments ca ON ca.id = s.course_assignment_id
            JOIN sections sec ON sec.id = ca.section_id
            WHERE sec.academic_year_id = :yearId AND s.session_date = :date AND s.status = 'TAKEN'
            """, nativeQuery = true)
    long sessionsTakenOn(Long yearId, LocalDate date);

    @Query(value = """
            SELECT c.name AS label, ROUND(AVG(sub.score * 20.0 / a.max_score), 2) AS value
            FROM submissions sub
            JOIN assignments a ON a.id = sub.assignment_id
            JOIN course_assignments ca ON ca.id = a.course_assignment_id
            JOIN courses c ON c.id = ca.course_id
            WHERE ca.section_id = :sectionId AND sub.score IS NOT NULL
            GROUP BY c.name
            ORDER BY c.name
            """, nativeQuery = true)
    List<LabelValueView> sectionCourseAverages(Long sectionId);

    @Query(value = """
            SELECT st.id AS "studentId",
                   sec.id AS "sectionId",
                   st.student_code AS code,
                   p.paternal_surname || COALESCE(' ' || p.maternal_surname, '') || ', ' || p.first_name AS name,
                   g.name || ' ' || sec.name AS section,
                   COALESCE(att.present, 0) AS present,
                   COALESCE(att.late, 0) AS late,
                   COALESCE(att.absent, 0) AS absent,
                   COALESCE(att.justified, 0) AS justified,
                   COALESCE(att.total, 0) AS total,
                   sc.average AS average,
                   COALESCE(sc.graded, 0) AS graded,
                   COALESCE(sb.delivered, 0) AS delivered,
                   COALESCE(sb.assigned, 0) AS assigned
            FROM enrollments e
            JOIN students st ON st.id = e.student_id
            JOIN persons p ON p.id = st.person_id
            JOIN sections sec ON sec.id = e.section_id
            JOIN grades g ON g.id = sec.grade_id
            LEFT JOIN (
                SELECT r.student_id,
                       SUM(CASE WHEN r.status = 'PRESENT' THEN 1 ELSE 0 END) AS present,
                       SUM(CASE WHEN r.status = 'LATE' THEN 1 ELSE 0 END) AS late,
                       SUM(CASE WHEN r.status = 'ABSENT' THEN 1 ELSE 0 END) AS absent,
                       SUM(CASE WHEN r.status = 'JUSTIFIED' THEN 1 ELSE 0 END) AS justified,
                       COUNT(*) AS total
                FROM attendance_records r
                JOIN attendance_sessions s ON s.id = r.attendance_session_id AND s.status <> 'OPEN'
                JOIN course_assignments ca ON ca.id = s.course_assignment_id
                WHERE ca.section_id IN (:sectionIds)
                GROUP BY r.student_id
            ) att ON att.student_id = st.id
            LEFT JOIN (
                SELECT sub.student_id,
                       ROUND(AVG(sub.score * 20.0 / a.max_score), 2) AS average,
                       COUNT(*) AS graded
                FROM submissions sub
                JOIN assignments a ON a.id = sub.assignment_id
                JOIN course_assignments ca ON ca.id = a.course_assignment_id
                WHERE ca.section_id IN (:sectionIds) AND sub.score IS NOT NULL
                GROUP BY sub.student_id
            ) sc ON sc.student_id = st.id
            LEFT JOIN (
                SELECT sub.student_id,
                       SUM(CASE WHEN sub.status IN ('SUBMITTED', 'GRADED', 'RETURNED') THEN 1 ELSE 0 END) AS delivered,
                       COUNT(*) AS assigned
                FROM submissions sub
                JOIN assignments a ON a.id = sub.assignment_id
                JOIN course_assignments ca ON ca.id = a.course_assignment_id
                WHERE ca.section_id IN (:sectionIds) AND a.status IN ('PUBLISHED', 'CLOSED')
                GROUP BY sub.student_id
            ) sb ON sb.student_id = st.id
            WHERE e.section_id IN (:sectionIds) AND e.status = 'ACTIVE'
            ORDER BY g.ordinal, sec.name, p.paternal_surname, p.maternal_surname, p.first_name
            """, nativeQuery = true)
    List<StudentPerformanceView> studentPerformance(Collection<Long> sectionIds);
}
