package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;

import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        String username,
        String email,
        RoleCode role,
        String roleName,
        UserStatus status,
        boolean mustChangePassword,
        boolean locked,
        OffsetDateTime lastLoginAt,
        PersonResponse person
) {
}
