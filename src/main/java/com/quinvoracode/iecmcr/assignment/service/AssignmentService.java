package com.quinvoracode.iecmcr.assignment.service;

import com.quinvoracode.iecmcr.assignment.dto.AssignmentRequest;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface AssignmentService {

    PageResponse<AssignmentResponse> listForTeacher(Long courseAssignmentId, AssignmentStatus status, Pageable pageable);

    PageResponse<AssignmentResponse> listForCurrentStudent(Long courseAssignmentId, Pageable pageable);

    AssignmentResponse get(Long assignmentId);

    void assertCanView(Long assignmentId);

    /** Igual que {@link #assertCanView(Long)} pero con el trabajo ya cargado (evita leerlo de nuevo). */
    void assertCanView(Assignment assignment);

    AssignmentResponse create(AssignmentRequest request);

    AssignmentResponse update(Long assignmentId, AssignmentRequest request);

    AssignmentResponse publish(Long assignmentId);

    AssignmentResponse close(Long assignmentId);

    void delete(Long assignmentId);

    AttachmentResponse addFileAttachment(Long assignmentId, MultipartFile file, String label);

    AttachmentResponse addLinkAttachment(Long assignmentId, LinkAttachmentRequest request);

    void removeAttachment(Long assignmentId, Long attachmentId);

    Assignment require(Long assignmentId);

    Assignment requireOwned(Long assignmentId);
}
