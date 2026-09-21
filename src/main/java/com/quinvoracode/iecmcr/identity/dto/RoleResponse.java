package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;

public record RoleResponse(
        Long id,
        RoleCode code,
        String name,
        String description,
        boolean systemRole,
        boolean active
) {
}
