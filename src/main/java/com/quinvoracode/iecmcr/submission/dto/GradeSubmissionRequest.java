package com.quinvoracode.iecmcr.submission.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record GradeSubmissionRequest(
        @NotNull(message = "La nota es obligatoria")
        @DecimalMin(value = "0.0", message = "La nota no puede ser negativa")
        BigDecimal score,

        @Size(max = 1000)
        String feedback,

        boolean returnToStudent
) {
}
