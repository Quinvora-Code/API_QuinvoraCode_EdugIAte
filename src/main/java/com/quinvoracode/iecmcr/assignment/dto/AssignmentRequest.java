package com.quinvoracode.iecmcr.assignment.dto;

import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record AssignmentRequest(
        @NotNull(message = "El curso es obligatorio")
        Long courseAssignmentId,

        Long academicPeriodId,

        @NotBlank(message = "El titulo es obligatorio")
        @Size(max = 160)
        String title,

        @Size(max = 5000)
        String description,

        @NotNull(message = "El tipo de trabajo es obligatorio")
        AssignmentType type,

        @NotNull(message = "La nota maxima es obligatoria")
        @DecimalMin(value = "1.0", message = "La nota maxima minima es 1")
        @DecimalMax(value = "100.0", message = "La nota maxima permitida es 100")
        BigDecimal maxScore,

        @NotNull(message = "La fecha de inicio es obligatoria")
        OffsetDateTime startDate,

        @NotNull(message = "La fecha de entrega es obligatoria")
        OffsetDateTime dueDate,

        boolean allowLate,

        @DecimalMin(value = "0.0", message = "La penalidad no puede ser negativa")
        @DecimalMax(value = "100.0", message = "La penalidad maxima es 100%")
        BigDecimal latePenaltyPercent,

        @Valid
        List<LinkAttachmentRequest> links
) {
}
