package com.quinvoracode.iecmcr.enrollment.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record PromotionResultResponse(
        Long batchId,
        String sourceSectionName,
        String targetSectionName,
        int promotedCount,
        int retainedCount,
        OffsetDateTime executedAt,
        List<String> warnings
) {
}
