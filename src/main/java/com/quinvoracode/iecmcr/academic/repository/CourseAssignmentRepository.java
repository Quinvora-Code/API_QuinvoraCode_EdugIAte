package com.quinvoracode.iecmcr.academic.repository;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseAssignmentRepository extends JpaRepository<CourseAssignment, Long> {

    @Query("""
            SELECT ca FROM CourseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE ca.section.id = :sectionId AND ca.active = TRUE
            ORDER BY ca.course.name ASC
            """)
    List<CourseAssignment> findActiveBySectionId(Long sectionId);

    @Query("""
            SELECT ca FROM CourseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE ca.teacher.id = :teacherId
              AND s.academicYear.id = :academicYearId
              AND ca.active = TRUE
            ORDER BY s.grade.ordinal ASC, s.name ASC, ca.course.name ASC
            """)
    List<CourseAssignment> findActiveByTeacherAndYear(Long teacherId, Long academicYearId);

    @Query("""
            SELECT ca.id FROM CourseAssignment ca
            WHERE ca.teacher.id = :teacherId AND ca.active = TRUE
            """)
    List<Long> findIdsByTeacherId(Long teacherId);

    @Query("SELECT ca.id FROM CourseAssignment ca WHERE ca.section.id = :sectionId AND ca.active = TRUE")
    List<Long> findActiveIdsBySectionId(Long sectionId);

    /** Cursos activos del docente con su salon: [courseAssignmentId, sectionId]. */
    @Query("SELECT ca.id, ca.section.id FROM CourseAssignment ca WHERE ca.teacher.id = :teacherId AND ca.active = TRUE")
    List<Object[]> findActiveIdsAndSectionsByTeacher(Long teacherId);

    @Query("""
            SELECT ca FROM CourseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE ca.id = :id
            """)
    Optional<CourseAssignment> findDetailedById(Long id);

    boolean existsBySectionIdAndCourseId(Long sectionId, Long courseId);

    boolean existsBySectionIdAndCourseIdAndIdNot(Long sectionId, Long courseId, Long id);

    long countByTeacherIdAndActiveTrue(Long teacherId);

    List<CourseAssignment> findByTeacherIdAndActiveTrue(Long teacherId);
}
