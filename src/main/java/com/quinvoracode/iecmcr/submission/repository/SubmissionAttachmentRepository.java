package com.quinvoracode.iecmcr.submission.repository;

import com.quinvoracode.iecmcr.submission.entity.SubmissionAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionAttachmentRepository extends JpaRepository<SubmissionAttachment, Long> {

    List<SubmissionAttachment> findBySubmissionId(Long submissionId);

    Optional<SubmissionAttachment> findFirstByFileId(Long fileId);
}
