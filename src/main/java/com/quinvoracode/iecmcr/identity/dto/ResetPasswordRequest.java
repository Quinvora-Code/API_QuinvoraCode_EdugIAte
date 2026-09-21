package com.quinvoracode.iecmcr.identity.dto;

import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @Size(min = 8, max = 72, message = "La contrasenia debe tener entre 8 y 72 caracteres")
        String newPassword,
        boolean forceChangeOnNextLogin
) {
}
