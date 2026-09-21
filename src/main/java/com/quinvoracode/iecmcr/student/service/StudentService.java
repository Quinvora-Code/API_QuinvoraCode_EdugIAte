package com.quinvoracode.iecmcr.student.service;

import com.quinvoracode.iecmcr.student.dto.StudentRequest;
import com.quinvoracode.iecmcr.student.dto.StudentResponse;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

public interface StudentService {

    PageResponse<StudentResponse> search(String search, StudentStatus status, Long sectionId, Long gradeId,
                                         Pageable pageable);

    StudentResponse get(Long studentId);

    StudentResponse getCurrentStudentProfile();

    StudentResponse create(StudentRequest request);

    StudentResponse update(Long studentId, StudentRequest request);

    StudentResponse changeStatus(Long studentId, StudentStatus status);

    Student require(Long studentId);
}
