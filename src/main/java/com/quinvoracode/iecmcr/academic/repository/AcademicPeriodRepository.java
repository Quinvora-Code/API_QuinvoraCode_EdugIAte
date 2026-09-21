package com.quinvoracode.iecmcr.academic.repository;

import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AcademicPeriodRepository extends JpaRepository<AcademicPeriod, Long> {

    List<AcademicPeriod> findByAcademicYearIdOrderByOrdinalAsc(Long academicYearId);

    Optional<AcademicPeriod> findFirstByAcademicYearIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long academicYearId, LocalDate from, LocalDate to);

    boolean existsByAcademicYearIdAndOrdinal(Long academicYearId, Integer ordinal);
}
