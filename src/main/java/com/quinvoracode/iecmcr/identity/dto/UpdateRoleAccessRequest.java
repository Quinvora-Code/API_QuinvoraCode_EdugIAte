package com.quinvoracode.iecmcr.identity.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdateRoleAccessRequest(
        @NotEmpty(message = "Debe enviar al menos un modulo")
        @Valid
        List<ModulePermissionRequest> modules
) {
}
