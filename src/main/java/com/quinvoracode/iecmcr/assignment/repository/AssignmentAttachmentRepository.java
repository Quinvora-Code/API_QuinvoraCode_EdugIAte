package com.quinvoracode.iecmcr.assignment.repository;

import com.quinvoracode.iecmcr.assignment.entity.AssignmentAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentAttachmentRepository extends JpaRepository<AssignmentAttachment, Long> {

    List<AssignmentAttachment> findByAssignmentId(Long assignmentId);

    /** Adjuntos de varios trabajos en una sola consulta (listados paginados). */
    @Query("""
            SELECT a FROM AssignmentAttachment a
            LEFT JOIN FETCH a.file
            WHERE a.assignment.id IN :assignmentIds
            ORDER BY a.id ASC
            """)
    List<AssignmentAttachment> findByAssignmentIdIn(Collection<Long> assignmentIds);

    Optional<AssignmentAttachment> findFirstByFileId(Long fileId);
}
