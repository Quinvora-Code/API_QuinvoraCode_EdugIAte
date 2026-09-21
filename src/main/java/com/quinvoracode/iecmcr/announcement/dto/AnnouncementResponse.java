package com.quinvoracode.iecmcr.announcement.dto;

import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementPriority;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.storage.dto.FileResponse;

import java.time.OffsetDateTime;
import java.util.List;

public record AnnouncementResponse(
        Long id,
        String title,
        String content,
        FileResponse image,
        Long authorId,
        String authorName,
        RoleCode authorRole,
        AnnouncementAudience audience,
        AnnouncementStatus status,
        AnnouncementPriority priority,
        boolean pinned,
        OffsetDateTime publishedAt,
        OffsetDateTime expiresAt,
        boolean read,
        List<AnnouncementTargetResponse> targets
) {
}
