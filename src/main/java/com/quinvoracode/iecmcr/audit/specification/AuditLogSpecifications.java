package com.quinvoracode.iecmcr.audit.specification;

import com.quinvoracode.iecmcr.audit.entity.AuditLog;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;

public final class AuditLogSpecifications {

    private AuditLogSpecifications() {
    }

    public static Specification<AuditLog> withAction(String action) {
        return (root, query, builder) -> action == null || action.isBlank()
                ? null
                : builder.like(builder.upper(root.get("action")), "%" + action.trim().toUpperCase() + "%");
    }

    public static Specification<AuditLog> byUser(Long userId) {
        return (root, query, builder) -> userId == null ? null : builder.equal(root.get("user").get("id"), userId);
    }

    public static Specification<AuditLog> from(OffsetDateTime from) {
        return (root, query, builder) -> from == null ? null : builder.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    public static Specification<AuditLog> to(OffsetDateTime to) {
        return (root, query, builder) -> to == null ? null : builder.lessThanOrEqualTo(root.get("createdAt"), to);
    }
}
