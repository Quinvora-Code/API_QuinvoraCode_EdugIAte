package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{4,60}$", message = "El usuario solo admite letras, numeros, punto, guion y guion bajo")
        String username,

        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 120)
        String email,

        @NotNull(message = "El rol es obligatorio")
        RoleCode role,

        @NotNull(message = "El estado es obligatorio")
        UserStatus status
) {
}
