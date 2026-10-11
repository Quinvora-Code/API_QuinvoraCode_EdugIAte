package com.quinvoracode.iecmcr.submission.repository;

import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    /**
     * Bloquea la entrega del alumno mientras se inicia o envia un intento: dos clics o dos pestanias ya no
     * crean intentos duplicados. El bloqueo es por fila, asi que no frena a los demas alumnos.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Submission s WHERE s.assignment.id = :assignmentId AND s.student.id = :studentId")
    Optional<Submission> findForUpdate(Long assignmentId, Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Submission s WHERE s.id = :submissionId")
    Optional<Submission> lockById(Long submissionId);

    /** Crea la entrega pendiente si aun no existe; no falla si otra peticion la creo al mismo tiempo. */
    @Modifying
    @Query(value = """
            INSERT INTO submissions (assignment_id, student_id, status, late, created_at, updated_at, created_by, updated_by, version)
            VALUES (:assignmentId, :studentId, 'PENDING', FALSE, now(), now(), :userId, :userId, 0)
            ON CONFLICT (assignment_id, student_id) DO NOTHING
            """, nativeQuery = true)
    int createPendingIfAbsent(Long assignmentId, Long studentId, Long userId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.student st JOIN FETCH st.person
            JOIN FETCH s.assignment a
            WHERE s.id = :id
            """)
    Optional<Submission> findDetailedById(Long id);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.student st JOIN FETCH st.person
            LEFT JOIN FETCH s.gradedBy gb LEFT JOIN FETCH gb.person
            WHERE s.assignment.id = :assignmentId
              AND (:status IS NULL OR s.status = :status)
            ORDER BY st.person.paternalSurname ASC, st.person.firstName ASC
            """)
    List<Submission> findByAssignment(Long assignmentId, SubmissionStatus status);

    @Query(value = """
            SELECT s FROM Submission s
            JOIN FETCH s.assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section sec JOIN FETCH sec.grade
            JOIN FETCH s.student st JOIN FETCH st.person
            LEFT JOIN FETCH s.gradedBy gb LEFT JOIN FETCH gb.person
            WHERE s.student.id = :studentId
              AND (:status IS NULL OR s.status = :status)
            """,
            countQuery = """
            SELECT COUNT(s) FROM Submission s
            WHERE s.student.id = :studentId
              AND (:status IS NULL OR s.status = :status)
            """)
    Page<Submission> findByStudent(Long studentId, SubmissionStatus status, Pageable pageable);

    List<Submission> findByAssignmentIdIn(List<Long> assignmentIds);

    boolean existsByAssignmentIdAndStatusIn(Long assignmentId, Collection<SubmissionStatus> statuses);

    /**
     * Indicadores de entrega de varios trabajos en una sola consulta:
     * [assignmentId, total, entregados, calificados, pendientes, tardios, promedio].
     */
    @Query("""
            SELECT s.assignment.id,
                   COUNT(s),
                   SUM(CASE WHEN s.status IN ('SUBMITTED', 'GRADED', 'RETURNED') THEN 1 ELSE 0 END),
                   SUM(CASE WHEN s.status IN ('GRADED', 'RETURNED') THEN 1 ELSE 0 END),
                   SUM(CASE WHEN s.status = 'PENDING' THEN 1 ELSE 0 END),
                   SUM(CASE WHEN s.late = TRUE THEN 1 ELSE 0 END),
                   AVG(s.score)
            FROM Submission s
            WHERE s.assignment.id IN :assignmentIds
            GROUP BY s.assignment.id
            """)
    List<Object[]> summarizeByAssignments(Collection<Long> assignmentIds);

    /**
     * Crea la entrega pendiente de cada alumno matriculado al publicar un trabajo, en una sola sentencia.
     * Los alumnos que ya tenian entrega se omiten (ON CONFLICT), asi republicar no duplica nada.
     */
    @Modifying
    @Query(value = """
            INSERT INTO submissions (assignment_id, student_id, status, late, created_at, updated_at, created_by, updated_by, version)
            SELECT :assignmentId, e.student_id, 'PENDING', FALSE, now(), now(), :userId, :userId, 0
            FROM enrollments e
            WHERE e.section_id = :sectionId AND e.status = 'ACTIVE'
            ON CONFLICT (assignment_id, student_id) DO NOTHING
            """, nativeQuery = true)
    int createPendingForSection(Long assignmentId, Long sectionId, Long userId);

    @Modifying
    @Query("""
            UPDATE Submission s
            SET s.status = com.quinvoracode.iecmcr.submission.enums.SubmissionStatus.MISSING,
                s.updatedAt = :moment,
                s.version = s.version + 1
            WHERE s.assignment.id = :assignmentId
              AND s.status = com.quinvoracode.iecmcr.submission.enums.SubmissionStatus.PENDING
            """)
    int markPendingAsMissing(Long assignmentId, OffsetDateTime moment);

    long countByStudentIdAndStatus(Long studentId, SubmissionStatus status);

    @Query("""
            SELECT COUNT(s) FROM Submission s
            WHERE s.assignment.courseAssignment.teacher.id = :teacherId AND s.status = 'SUBMITTED'
            """)
    long countPendingReviewByTeacher(Long teacherId);
}
