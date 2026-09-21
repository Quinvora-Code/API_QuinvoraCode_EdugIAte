package com.quinvoracode.iecmcr.academic.controller;

import com.quinvoracode.iecmcr.academic.dto.GradeResponse;
import com.quinvoracode.iecmcr.academic.service.GradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Grados")
@RestController
@RequestMapping("/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;

    @Operation(summary = "Lista los grados activos del nivel secundaria")
    @GetMapping
    public ResponseEntity<List<GradeResponse>> list() {
        return ResponseEntity.ok(gradeService.listActive());
    }
}
