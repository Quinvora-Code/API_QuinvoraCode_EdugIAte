package com.quinvoracode.iecmcr.audit.service.impl;

import com.quinvoracode.iecmcr.audit.dto.AuditLogResponse;
import com.quinvoracode.iecmcr.audit.entity.AuditLog;
import com.quinvoracode.iecmcr.audit.repository.AuditLogRepository;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.audit.specification.AuditLogSpecifications;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private static final int MAX_DETAIL_LENGTH = 1000;
    private static final int MAX_USER_AGENT_LENGTH = 255;

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, Long entityId, String detail) {
        AppUserDetails current = SecurityUtils.currentUserOrNull();
        recordFor(current == null ? null : current.getId(),
                current == null ? null : current.getUsername(),
                action, entityType, entityId, detail);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFor(Long userId, String username, String action, String entityType, Long entityId, String detail) {
        try {
            HttpServletRequest request = currentRequest();
            AuditLog auditLog = AuditLog.builder()
                    .user(userId == null ? null : userRepository.getReferenceById(userId))
                    .username(username)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .detail(truncate(detail, MAX_DETAIL_LENGTH))
                    .ipAddress(request == null ? null : clientIp(request))
                    .userAgent(request == null ? null : truncate(request.getHeader("User-Agent"), MAX_USER_AGENT_LENGTH))
                    .createdAt(OffsetDateTime.now())
                    .build();
            auditLogRepository.save(auditLog);
        } catch (RuntimeException ex) {
            log.warn("No se pudo registrar la auditoria de la accion {}", action, ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(String action, Long userId, OffsetDateTime from, OffsetDateTime to,
                                                 Pageable pageable) {
        Specification<AuditLog> specification = Specification.allOf(
                AuditLogSpecifications.withAction(action),
                AuditLogSpecifications.byUser(userId),
                AuditLogSpecifications.from(from),
                AuditLogSpecifications.to(to));
        return PageResponse.from(auditLogRepository.findAll(specification, pageable), log -> new AuditLogResponse(
                log.getId(),
                log.getUser() == null ? null : log.getUser().getId(),
                log.getUsername(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetail(),
                log.getIpAddress(),
                log.getCreatedAt()));
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
