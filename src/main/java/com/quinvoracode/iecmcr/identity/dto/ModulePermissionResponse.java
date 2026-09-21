package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.ModuleCategory;

public record ModulePermissionResponse(
        Long moduleId,
        String code,
        String name,
        String description,
        ModuleCategory category,
        String frontendPath,
        String icon,
        Integer displayOrder,
        boolean configurable,
        boolean canView,
        boolean canCreate,
        boolean canUpdate,
        boolean canDelete
) {
}
