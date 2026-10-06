package com.quinvoracode.iecmcr.submission.service;

import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.LinkAttachmentRequest;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.submission.dto.GradeSubmissionRequest;
import com.quinvoracode.iecmcr.submission.dto.SubmissionResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmitRequest;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface SubmissionService {

    PageResponse<SubmissionResponse> listForCurrentStudent(SubmissionStatus status, Pageable pageable);

    List<SubmissionResponse> listByAssignment(Long assignmentId, SubmissionStatus status);

    SubmissionResponse getMySubmission(Long assignmentId);

    SubmissionResponse get(Long submissionId);

    void assertCanView(Long submissionId);

    AttachmentResponse addFile(Long submissionId, MultipartFile file, String label);

    AttachmentResponse addLink(Long submissionId, LinkAttachmentRequest request);

    void removeAttachment(Long submissionId, Long attachmentId);

    SubmissionResponse submit(Long submissionId, SubmitRequest request);

    SubmissionResponse grade(Long submissionId, GradeSubmissionRequest request);

    Submission requireOwnedByCurrentStudent(Long submissionId);
}
