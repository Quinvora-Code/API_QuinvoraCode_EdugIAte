package com.quinvoracode.iecmcr.academic.service.impl;

import com.quinvoracode.iecmcr.academic.dto.GradeResponse;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.GradeRepository;
import com.quinvoracode.iecmcr.academic.service.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GradeServiceImpl implements GradeService {

    private final GradeRepository gradeRepository;
    private final AcademicMapper academicMapper;

    @Override
    @Transactional(readOnly = true)
    public List<GradeResponse> listActive() {
        return gradeRepository.findByActiveTrueOrderByOrdinalAsc().stream()
                .map(academicMapper::toResponse)
                .toList();
    }
}
