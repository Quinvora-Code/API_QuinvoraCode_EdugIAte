package com.quinvoracode.iecmcr.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record ModulePermissionRequest(
        @NotBlank(message = "El codigo del modulo es obligatorio")
        String moduleCode,
        boolean canView,
        boolean canCreate,
        boolean canUpdate,
        boolean canDelete
) {
}
