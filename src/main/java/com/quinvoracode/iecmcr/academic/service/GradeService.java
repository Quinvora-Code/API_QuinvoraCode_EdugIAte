package com.quinvoracode.iecmcr.academic.service;

import com.quinvoracode.iecmcr.academic.dto.GradeResponse;

import java.util.List;

public interface GradeService {

    List<GradeResponse> listActive();
}
