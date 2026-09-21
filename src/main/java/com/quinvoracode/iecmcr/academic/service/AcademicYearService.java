package com.quinvoracode.iecmcr.academic.service;

import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodResponse;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearResponse;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AcademicYearService {

    List<AcademicYearResponse> list();

    AcademicYearResponse get(Long academicYearId);

    AcademicYearResponse getActive();

    AcademicYearResponse create(AcademicYearRequest request);

    AcademicYearResponse update(Long academicYearId, AcademicYearRequest request);

    AcademicYearResponse activate(Long academicYearId);

    AcademicYearResponse close(Long academicYearId);

    AcademicPeriodResponse addPeriod(Long academicYearId, AcademicPeriodRequest request);

    AcademicPeriodResponse updatePeriod(Long periodId, AcademicPeriodRequest request);

    void deletePeriod(Long periodId);

    AcademicYear requireActive();

    AcademicYear requireById(Long academicYearId);

    Optional<Long> findPeriodIdFor(Long academicYearId, LocalDate date);
}
