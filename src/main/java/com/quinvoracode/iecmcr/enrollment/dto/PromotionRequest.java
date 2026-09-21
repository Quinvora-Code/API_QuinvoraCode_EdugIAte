package com.quinvoracode.iecmcr.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PromotionRequest(
        @NotNull(message = "El salon de origen es obligatorio")
        Long sourceSectionId,

        @NotNull(message = "El salon destino es obligatorio")
        Long targetSectionId,

        List<Long> promotedStudentIds,

        List<Long> retainedStudentIds,

        Long retainedSectionId,

        @Size(max = 400)
        String notes
) {
}
