package com.quinvoracode.iecmcr.academic.service;

import com.quinvoracode.iecmcr.academic.dto.SectionRequest;
import com.quinvoracode.iecmcr.academic.dto.SectionResponse;
import com.quinvoracode.iecmcr.academic.entity.Section;

import java.util.List;

public interface SectionService {

    List<SectionResponse> listByAcademicYear(Long academicYearId, boolean onlyActive);

    List<SectionResponse> listByActiveYear();

    SectionResponse get(Long sectionId);

    SectionResponse create(SectionRequest request);

    SectionResponse update(Long sectionId, SectionRequest request);

    SectionResponse changeStatus(Long sectionId, boolean active);

    Section require(Long sectionId);
}
