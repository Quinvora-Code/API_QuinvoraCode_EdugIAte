package com.quinvoracode.iecmcr.audit.service;

import com.quinvoracode.iecmcr.audit.dto.AuditLogResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;

public interface AuditService {

    void record(String action, String entityType, Long entityId, String detail);

    void recordFor(Long userId, String username, String action, String entityType, Long entityId, String detail);

    PageResponse<AuditLogResponse> search(String action, Long userId, OffsetDateTime from, OffsetDateTime to,
                                          Pageable pageable);
}
