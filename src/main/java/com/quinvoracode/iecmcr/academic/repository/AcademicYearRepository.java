package com.quinvoracode.iecmcr.academic.repository;

import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    Optional<AcademicYear> findByYear(Integer year);

    Optional<AcademicYear> findFirstByStatusOrderByYearDesc(AcademicYearStatus status);

    List<AcademicYear> findAllByOrderByYearDesc();

    boolean existsByYear(Integer year);
}
