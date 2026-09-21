package com.quinvoracode.iecmcr.enrollment.service;

import com.quinvoracode.iecmcr.enrollment.dto.PromotionPreviewResponse;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionRequest;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionResultResponse;

public interface PromotionService {

    PromotionPreviewResponse preview(Long sourceSectionId, Long targetAcademicYearId);

    PromotionResultResponse promote(PromotionRequest request);
}
