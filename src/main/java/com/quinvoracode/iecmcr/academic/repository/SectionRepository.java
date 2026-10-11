package com.quinvoracode.iecmcr.academic.repository;

import com.quinvoracode.iecmcr.academic.entity.Section;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SectionRepository extends JpaRepository<Section, Long> {

    @Query("""
            SELECT s FROM Section s
            JOIN FETCH s.grade g
            LEFT JOIN FETCH s.tutorTeacher t
            WHERE s.academicYear.id = :academicYearId
              AND (:onlyActive = FALSE OR s.active = TRUE)
            ORDER BY g.ordinal ASC, s.name ASC
            """)
    List<Section> findByAcademicYear(Long academicYearId, boolean onlyActive);

    /** Bloquea el salon mientras se matricula: dos matriculas simultaneas no superan la capacidad. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Section s WHERE s.id = :id")
    Optional<Section> lockById(Long id);

    Optional<Section> findByAcademicYearIdAndGradeIdAndName(Long academicYearId, Long gradeId, String name);

    boolean existsByAcademicYearIdAndGradeIdAndName(Long academicYearId, Long gradeId, String name);

    List<Section> findByAcademicYearIdAndGradeIdOrderByNameAsc(Long academicYearId, Long gradeId);

    long countByAcademicYearId(Long academicYearId);
}
