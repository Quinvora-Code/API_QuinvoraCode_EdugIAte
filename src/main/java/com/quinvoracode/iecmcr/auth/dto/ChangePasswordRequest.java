package com.quinvoracode.iecmcr.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "La contrasenia actual es obligatoria")
        String currentPassword,

        @NotBlank(message = "La nueva contrasenia es obligatoria")
        @Size(min = 8, max = 72, message = "La nueva contrasenia debe tener entre 8 y 72 caracteres")
        String newPassword,

        @NotBlank(message = "La confirmacion es obligatoria")
        String confirmPassword
) {
}
