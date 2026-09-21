package com.quinvoracode.iecmcr.teacher.service;

import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.teacher.dto.TeacherRequest;
import com.quinvoracode.iecmcr.teacher.dto.TeacherResponse;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TeacherService {

    PageResponse<TeacherResponse> search(String search, TeacherStatus status, Pageable pageable);

    List<TeacherResponse> listActive();

    TeacherResponse get(Long teacherId);

    TeacherResponse getCurrentTeacherProfile();

    TeacherResponse create(TeacherRequest request);

    TeacherResponse update(Long teacherId, TeacherRequest request);

    TeacherResponse changeStatus(Long teacherId, TeacherStatus status);

    Teacher require(Long teacherId);
}
