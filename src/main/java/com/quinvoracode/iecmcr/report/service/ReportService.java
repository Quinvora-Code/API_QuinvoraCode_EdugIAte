package com.quinvoracode.iecmcr.report.service;

import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.report.dto.SectionReportResponse;
import com.quinvoracode.iecmcr.shared.dto.OptionResponse;

import java.util.List;

public interface ReportService {

    List<OptionResponse> availableSections();

    SectionReportResponse sectionReport(Long sectionId);

    List<StudentPerformanceResponse> studentsAtRisk();
}
