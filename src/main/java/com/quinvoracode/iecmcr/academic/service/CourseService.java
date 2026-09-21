package com.quinvoracode.iecmcr.academic.service;

import com.quinvoracode.iecmcr.academic.dto.CourseRequest;
import com.quinvoracode.iecmcr.academic.dto.CourseResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CourseService {

    PageResponse<CourseResponse> search(String search, Boolean active, Pageable pageable);

    List<CourseResponse> listActive();

    CourseResponse get(Long courseId);

    CourseResponse create(CourseRequest request);

    CourseResponse update(Long courseId, CourseRequest request);

    CourseResponse changeStatus(Long courseId, boolean active);
}
