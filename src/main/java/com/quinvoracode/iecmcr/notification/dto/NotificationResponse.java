package com.quinvoracode.iecmcr.notification.dto;

import com.quinvoracode.iecmcr.notification.enums.NotificationType;

import java.time.OffsetDateTime;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        String referenceType,
        Long referenceId,
        boolean read,
        OffsetDateTime createdAt
) {
}
