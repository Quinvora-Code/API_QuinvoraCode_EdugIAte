package com.quinvoracode.iecmcr.submission.mapper;

import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.storage.mapper.FileMapper;
import com.quinvoracode.iecmcr.submission.dto.SubmissionResponse;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.entity.SubmissionAttachment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SubmissionMapper {

    private final FileMapper fileMapper;

    public SubmissionResponse toResponse(Submission submission, List<SubmissionAttachment> attachments) {
        Assignment assignment = submission.getAssignment();
        return new SubmissionResponse(
                submission.getId(),
                assignment.getId(),
                assignment.getTitle(),
                assignment.getType(),
                assignment.getCourseAssignment().getCourse().getName(),
                assignment.getCourseAssignment().getSection().getDisplayName(),
                assignment.getMaxScore(),
                assignment.getDueDate(),
                assignment.isOpenForSubmission(OffsetDateTime.now()),
                submission.getStudent().getId(),
                submission.getStudent().getStudentCode(),
                submission.getStudent().getPerson().getListingName(),
                submission.getStatus(),
                submission.getStudentNote(),
                submission.getSubmittedAt(),
                submission.isLate(),
                submission.getScore(),
                submission.getFeedback(),
                submission.getGradedAt(),
                submission.getGradedBy() == null ? null : submission.getGradedBy().getPerson().getFullName(),
                attachments == null ? List.of() : attachments.stream().map(this::toResponse).toList());
    }

    public AttachmentResponse toResponse(SubmissionAttachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getType(),
                attachment.getLabel(),
                attachment.getUrl(),
                fileMapper.toResponse(attachment.getFile()));
    }
}
