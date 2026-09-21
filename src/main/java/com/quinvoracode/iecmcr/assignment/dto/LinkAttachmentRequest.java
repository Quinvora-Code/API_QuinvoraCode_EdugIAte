package com.quinvoracode.iecmcr.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LinkAttachmentRequest(
        @NotBlank(message = "El enlace es obligatorio")
        @Pattern(regexp = "^https?://.{3,490}$", message = "El enlace debe iniciar con http o https")
        String url,

        @Size(max = 160)
        String label
) {
}
