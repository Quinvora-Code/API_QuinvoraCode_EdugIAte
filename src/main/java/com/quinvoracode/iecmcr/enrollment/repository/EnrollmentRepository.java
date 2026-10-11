package com.quinvoracode.iecmcr.enrollment.repository;

import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);

    boolean existsByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s JOIN FETCH s.person
            WHERE e.section.id = :sectionId AND e.status = :status
            ORDER BY s.person.paternalSurname ASC, s.person.maternalSurname ASC, s.person.firstName ASC
            """)
    List<Enrollment> findBySectionAndStatus(Long sectionId, EnrollmentStatus status);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.section sec JOIN FETCH sec.grade
            JOIN FETCH e.academicYear
            WHERE e.student.id = :studentId
            ORDER BY e.academicYear.year DESC
            """)
    List<Enrollment> findHistoryByStudent(Long studentId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.section sec JOIN FETCH sec.grade
            JOIN FETCH e.academicYear ay
            WHERE e.student.id = :studentId AND e.status = :status AND ay.status = 'ACTIVE'
            """)
    Optional<Enrollment> findActiveEnrollment(Long studentId, EnrollmentStatus status);

    /** Matriculas activas (anio activo) de varios alumnos en una sola consulta, para listados paginados. */
    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.section sec JOIN FETCH sec.grade
            JOIN FETCH e.academicYear ay
            WHERE e.student.id IN :studentIds AND e.status = 'ACTIVE' AND ay.status = 'ACTIVE'
            """)
    List<Enrollment> findActiveEnrollments(Collection<Long> studentIds);

    @Query("SELECT e.student.id FROM Enrollment e WHERE e.section.id = :sectionId AND e.status = 'ACTIVE'")
    List<Long> findActiveStudentIdsBySection(Long sectionId);

    /** Salon y grado de la matricula activa del alumno en el anio activo: [sectionId, gradeId]. */
    @Query("""
            SELECT e.section.id, e.section.grade.id FROM Enrollment e
            WHERE e.student.id = :studentId AND e.status = 'ACTIVE' AND e.academicYear.status = 'ACTIVE'
            """)
    List<Object[]> findActiveSectionAndGrade(Long studentId);

    /** Alumnos activos por salon en una sola consulta: [sectionId, cantidad]. */
    @Query("""
            SELECT e.section.id, COUNT(e) FROM Enrollment e
            WHERE e.section.id IN :sectionIds AND e.status = 'ACTIVE'
            GROUP BY e.section.id
            """)
    List<Object[]> countActiveBySections(Collection<Long> sectionIds);

    @Modifying
    @Query("""
            UPDATE Enrollment e SET e.status = 'CLOSED'
            WHERE e.academicYear.id = :academicYearId AND e.status = 'ACTIVE'
            """)
    int closeActiveEnrollments(Long academicYearId);

    long countBySectionIdAndStatus(Long sectionId, EnrollmentStatus status);

    long countByAcademicYearIdAndStatus(Long academicYearId, EnrollmentStatus status);
}
