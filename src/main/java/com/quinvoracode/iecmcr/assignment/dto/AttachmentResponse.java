package com.quinvoracode.iecmcr.assignment.dto;

import com.quinvoracode.iecmcr.storage.dto.FileResponse;
import com.quinvoracode.iecmcr.storage.enums.AttachmentType;

public record AttachmentResponse(
        Long id,
        AttachmentType type,
        String label,
        String url,
        FileResponse file
) {
}
