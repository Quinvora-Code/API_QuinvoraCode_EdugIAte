package com.quinvoracode.iecmcr.announcement.dto;

import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public record AnnouncementRequest(
        @NotBlank(message = "El titulo es obligatorio")
        @Size(max = 160)
        String title,

        @NotBlank(message = "La descripcion es obligatoria")
        @Size(max = 8000)
        String content,

        @NotNull(message = "La audiencia es obligatoria")
        AnnouncementAudience audience,

        AnnouncementPriority priority,

        boolean pinned,

        OffsetDateTime expiresAt,

        @Valid
        List<AnnouncementTargetRequest> targets
) {
}
