package com.quinvoracode.iecmcr.audit.service.impl;

import com.quinvoracode.iecmcr.audit.dto.AuditLogResponse;
import com.quinvoracode.iecmcr.audit.entity.AuditLog;
import com.quinvoracode.iecmcr.audit.repository.AuditLogRepository;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.audit.specification.AuditLogSpecifications;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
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
    private static final int MAX_IP_LENGTH = 60;
    private static final int MAX_CODE_LENGTH = 60;

    private final AuditLogRepository auditLogRepository;
    private final AuditWriter auditWriter;

    @Override
    public void record(String action, String entityType, Long entityId, String detail) {
        AppUserDetails current = SecurityUtils.currentUserOrNull();
        recordFor(current == null ? null : current.getId(),
                current == null ? null : current.getUsername(),
                action, entityType, entityId, detail);
    }

    /**
     * Encola el registro: no abre transaccion ni pide conexion. Los datos de la peticion (IP, navegador) se
     * toman aqui porque el escritor corre en otro hilo.
     */
    @Override
    public void recordFor(Long userId, String username, String action, String entityType, Long entityId, String detail) {
        try {
            HttpServletRequest request = currentRequest();
            auditWriter.enqueue(new AuditWriter.AuditEntry(
                    userId,
                    truncate(username, MAX_CODE_LENGTH),
                    truncate(action, MAX_CODE_LENGTH),
                    truncate(entityType, MAX_CODE_LENGTH),
                    entityId,
                    truncate(detail, MAX_DETAIL_LENGTH),
                    request == null ? null : truncate(clientIp(request), MAX_IP_LENGTH),
                    request == null ? null : truncate(request.getHeader("User-Agent"), MAX_USER_AGENT_LENGTH),
                    OffsetDateTime.now()));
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
