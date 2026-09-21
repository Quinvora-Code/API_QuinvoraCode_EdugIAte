package com.quinvoracode.iecmcr.announcement.dto;

import com.quinvoracode.iecmcr.announcement.enums.AnnouncementTargetType;
import jakarta.validation.constraints.NotNull;

public record AnnouncementTargetRequest(
        @NotNull(message = "El tipo de destinatario es obligatorio")
        AnnouncementTargetType targetType,

        @NotNull(message = "El destinatario es obligatorio")
        Long targetId
) {
}
