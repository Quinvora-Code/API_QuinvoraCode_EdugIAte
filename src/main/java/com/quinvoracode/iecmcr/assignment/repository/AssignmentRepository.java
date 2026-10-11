package com.quinvoracode.iecmcr.assignment.repository;

import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Query("""
            SELECT a FROM Assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE a.id = :id
            """)
    Optional<Assignment> findDetailedById(Long id);

    @Query("""
            SELECT a FROM Assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            LEFT JOIN FETCH a.academicPeriod
            WHERE ca.teacher.id = :teacherId
              AND (:courseAssignmentId IS NULL OR ca.id = :courseAssignmentId)
              AND (:status IS NULL OR a.status = :status)
              AND s.academicYear.id = :academicYearId
            """)
    Page<Assignment> findForTeacher(Long teacherId, Long courseAssignmentId, AssignmentStatus status,
                                    Long academicYearId, Pageable pageable);

    @Query("""
            SELECT a FROM Assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            LEFT JOIN FETCH a.academicPeriod
            WHERE ca.section.id = :sectionId
              AND a.status IN :statuses
              AND (:courseAssignmentId IS NULL OR ca.id = :courseAssignmentId)
            """)
    Page<Assignment> findForSection(Long sectionId, List<AssignmentStatus> statuses, Long courseAssignmentId, Pageable pageable);

    @Query("""
            SELECT COUNT(a) FROM Assignment a
            WHERE a.courseAssignment.teacher.id = :teacherId AND a.status = :status
            """)
    long countByTeacherAndStatus(Long teacherId, AssignmentStatus status);

    @Query("""
            SELECT a FROM Assignment a
            JOIN FETCH a.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            LEFT JOIN FETCH a.academicPeriod
            WHERE ca.section.id = :sectionId
              AND a.status = 'PUBLISHED'
              AND a.dueDate BETWEEN :from AND :to
            ORDER BY a.dueDate ASC
            """)
    List<Assignment> findUpcomingForSection(Long sectionId, OffsetDateTime from, OffsetDateTime to);

    List<Assignment> findByCourseAssignmentIdAndStatus(Long courseAssignmentId, AssignmentStatus status);

    boolean existsByStatus(AssignmentStatus status);

    /** Trabajos en borrador cuya hora de publicacion programada ya llego. */
    List<Assignment> findByStatusAndScheduledAtLessThanEqual(AssignmentStatus status, OffsetDateTime momento);
}
