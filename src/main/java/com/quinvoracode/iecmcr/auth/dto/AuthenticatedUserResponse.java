package com.quinvoracode.iecmcr.auth.dto;

import com.quinvoracode.iecmcr.identity.dto.ModulePermissionResponse;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;

import java.util.List;

public record AuthenticatedUserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        RoleCode role,
        String roleName,
        Long personId,
        Long studentId,
        Long teacherId,
        String photoUrl,
        boolean mustChangePassword,
        List<ModulePermissionResponse> modules
) {
}
