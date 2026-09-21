package com.quinvoracode.iecmcr.enrollment.controller;

import com.quinvoracode.iecmcr.enrollment.dto.PromotionPreviewResponse;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionRequest;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionResultResponse;
import com.quinvoracode.iecmcr.enrollment.service.PromotionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Promocion de salones")
@RestController
@RequestMapping("/promotions")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionService promotionService;

    @Operation(summary = "Vista previa de la promocion de un salon con sus candidatos")
    @GetMapping("/preview")
    @PreAuthorize("@access.canView('ADMIN_PROMOTIONS')")
    public ResponseEntity<PromotionPreviewResponse> preview(@RequestParam Long sourceSectionId,
                                                            @RequestParam Long targetAcademicYearId) {
        return ResponseEntity.ok(promotionService.preview(sourceSectionId, targetAcademicYearId));
    }

    @Operation(summary = "Promueve a los alumnos de un salon al siguiente grado")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_PROMOTIONS')")
    public ResponseEntity<PromotionResultResponse> promote(@Valid @RequestBody PromotionRequest request) {
        return ResponseEntity.ok(promotionService.promote(request));
    }
}
