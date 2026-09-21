package com.quinvoracode.iecmcr.audit.dto;

import java.time.OffsetDateTime;

public record AuditLogResponse(
        Long id,
        Long userId,
        String username,
        String action,
        String entityType,
        Long entityId,
        String detail,
        String ipAddress,
        OffsetDateTime createdAt
) {
}
