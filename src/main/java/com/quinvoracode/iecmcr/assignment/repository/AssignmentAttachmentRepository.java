package com.quinvoracode.iecmcr.assignment.repository;

import com.quinvoracode.iecmcr.assignment.entity.AssignmentAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentAttachmentRepository extends JpaRepository<AssignmentAttachment, Long> {

    List<AssignmentAttachment> findByAssignmentId(Long assignmentId);

    Optional<AssignmentAttachment> findFirstByFileId(Long fileId);
}
