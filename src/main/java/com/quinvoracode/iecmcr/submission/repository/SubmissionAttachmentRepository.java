package com.quinvoracode.iecmcr.submission.repository;

import com.quinvoracode.iecmcr.submission.entity.SubmissionAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionAttachmentRepository extends JpaRepository<SubmissionAttachment, Long> {

    List<SubmissionAttachment> findBySubmissionId(Long submissionId);

    /** Adjuntos de varias entregas en una sola consulta (listados). */
    @Query("""
            SELECT a FROM SubmissionAttachment a
            LEFT JOIN FETCH a.file
            WHERE a.submission.id IN :submissionIds
            ORDER BY a.id ASC
            """)
    List<SubmissionAttachment> findBySubmissionIdIn(Collection<Long> submissionIds);

    boolean existsBySubmissionId(Long submissionId);

    Optional<SubmissionAttachment> findFirstByFileId(Long fileId);
}
