package com.quinvoracode.iecmcr.enrollment.dto;

import com.quinvoracode.iecmcr.academic.dto.SectionResponse;

import java.util.List;

public record PromotionPreviewResponse(
        SectionResponse sourceSection,
        List<SectionResponse> suggestedTargetSections,
        List<PromotionCandidateResponse> candidates
) {
}
