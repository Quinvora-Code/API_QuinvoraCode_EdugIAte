package com.quinvoracode.iecmcr.identity.dto;

import java.util.List;

public record RoleAccessResponse(RoleResponse role, List<ModulePermissionResponse> modules) {
}
