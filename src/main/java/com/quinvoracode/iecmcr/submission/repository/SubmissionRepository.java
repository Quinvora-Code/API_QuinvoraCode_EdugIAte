package com.quinvoracode.iecmcr.submission.repository;

import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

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
            WHERE s.assignment.id = :assignmentId
              AND (:status IS NULL OR s.status = :status)
            ORDER BY st.person.paternalSurname ASC, st.person.firstName ASC
            """)
    List<Submission> findByAssignment(Long assignmentId, SubmissionStatus status);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            WHERE s.student.id = :studentId
              AND (:status IS NULL OR s.status = :status)
            """)
    Page<Submission> findByStudent(Long studentId, SubmissionStatus status, Pageable pageable);

    List<Submission> findByAssignmentIdIn(List<Long> assignmentIds);

    long countByStudentIdAndStatus(Long studentId, SubmissionStatus status);

    @Query("""
            SELECT s.status, COUNT(s) FROM Submission s
            WHERE s.student.id = :studentId
            GROUP BY s.status
            """)
    List<Object[]> summarizeStatusesByStudent(Long studentId);

    @Query("""
            SELECT COUNT(s) FROM Submission s
            WHERE s.assignment.courseAssignment.teacher.id = :teacherId AND s.status = 'SUBMITTED'
            """)
    long countPendingReviewByTeacher(Long teacherId);

    @Query("""
            SELECT AVG(s.score) FROM Submission s
            WHERE s.student.id = :studentId AND s.status = 'GRADED'
            """)
    Double averageScoreByStudent(Long studentId);

    @Query("""
            SELECT COUNT(s) FROM Submission s
            WHERE s.student.id = :studentId AND s.status = 'GRADED'
              AND s.score >= (s.assignment.maxScore * 0.55)
            """)
    long countApprovedByStudent(Long studentId);

    @Query("""
            SELECT COUNT(s) FROM Submission s
            WHERE s.student.id = :studentId AND s.status = 'GRADED'
              AND s.score < (s.assignment.maxScore * 0.55)
            """)
    long countFailedByStudent(Long studentId);
}
