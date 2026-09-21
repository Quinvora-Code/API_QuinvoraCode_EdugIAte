package com.quinvoracode.iecmcr.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CourseRequest(
        @NotBlank(message = "El codigo del curso es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "El codigo solo admite letras, numeros, guion y guion bajo")
        String code,

        @NotBlank(message = "El nombre del curso es obligatorio")
        @Size(max = 120)
        String name,

        @Size(max = 400)
        String description,

        @Size(max = 80)
        String area
) {
}
