package com.quinvoracode.iecmcr.storage.service.impl;

import com.quinvoracode.iecmcr.assignment.repository.AssignmentAttachmentRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.service.FileAccessService;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import com.quinvoracode.iecmcr.submission.repository.SubmissionAttachmentRepository;
import com.quinvoracode.iecmcr.submission.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileAccessServiceImpl implements FileAccessService {

    private final StorageService storageService;
    private final AssignmentAttachmentRepository assignmentAttachmentRepository;
    private final SubmissionAttachmentRepository submissionAttachmentRepository;
    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;

    @Override
    @Transactional(readOnly = true)
    public FileObject requireReadable(Long fileId) {
        FileObject file = storageService.require(fileId);
        AppUserDetails user = SecurityUtils.currentUser();
        if (user.getRoleCode().isAdministrative() || uploadedBy(file, user)) {
            return file;
        }
        switch (file.getScope()) {
            case PROFILE_PHOTO, ANNOUNCEMENT, GENERAL -> {
            }
            case ASSIGNMENT -> assignmentAttachmentRepository.findFirstByFileId(fileId)
                    .ifPresentOrElse(attachment -> assignmentService.assertCanView(attachment.getAssignment().getId()),
                            FileAccessServiceImpl::deny);
            case SUBMISSION -> submissionAttachmentRepository.findFirstByFileId(fileId)
                    .ifPresentOrElse(attachment -> submissionService.assertCanView(attachment.getSubmission().getId()),
                            FileAccessServiceImpl::deny);
        }
        return file;
    }

    private boolean uploadedBy(FileObject file, AppUserDetails user) {
        return file.getUploadedBy() != null && file.getUploadedBy().getId().equals(user.getId());
    }

    private static void deny() {
        throw new AccessDeniedOperationException("No tiene acceso a este archivo");
    }
}
