package com.quinvoracode.iecmcr.report.service.impl;

import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.dashboard.dto.ChartPoint;
import com.quinvoracode.iecmcr.dashboard.dto.RiskLevel;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.dashboard.repository.DashboardStatsRepository;
import com.quinvoracode.iecmcr.dashboard.service.support.PerformanceCalculator;
import com.quinvoracode.iecmcr.report.dto.SectionReportResponse;
import com.quinvoracode.iecmcr.report.service.ReportService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.OptionResponse;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final SectionRepository sectionRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final DashboardStatsRepository statsRepository;
    private final AcademicYearService academicYearService;
    private final PerformanceCalculator calculator;

    @Override
    @Transactional(readOnly = true)
    public List<OptionResponse> availableSections() {
        return scopedSections().stream()
                .map(section -> new OptionResponse(section.getId(), section.getGrade().getName(), section.getDisplayName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SectionReportResponse sectionReport(Long sectionId) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Salon", sectionId));
        assertInScope(sectionId);

        List<StudentPerformanceResponse> students = calculator.evaluateAll(
                statsRepository.studentPerformance(List.of(sectionId)));

        long present = students.stream().mapToLong(StudentPerformanceResponse::present).sum();
        long late = students.stream().mapToLong(StudentPerformanceResponse::late).sum();
        long justified = students.stream().mapToLong(StudentPerformanceResponse::justified).sum();
        long absent = students.stream().mapToLong(StudentPerformanceResponse::absent).sum();
        long sessions = students.stream().mapToLong(StudentPerformanceResponse::totalSessions).sum();
        long delivered = students.stream().mapToLong(StudentPerformanceResponse::delivered).sum();
        long assigned = students.stream().mapToLong(StudentPerformanceResponse::assigned).sum();

        List<ChartPoint> riskDistribution = List.of(
                new ChartPoint("Sin riesgo", calculator.countLevel(students, RiskLevel.LOW)),
                new ChartPoint("En observacion", calculator.countLevel(students, RiskLevel.MEDIUM)),
                new ChartPoint("En riesgo", calculator.countLevel(students, RiskLevel.HIGH)));

        return new SectionReportResponse(
                section.getId(),
                section.getDisplayName(),
                section.getTutorTeacher() == null ? null : section.getTutorTeacher().getPerson().getFullName(),
                students.size(),
                sessions == 0 ? null : calculator.rate(present + late + justified, sessions),
                calculator.average(students, StudentPerformanceResponse::averageScore),
                assigned == 0 ? null : calculator.rate(delivered, assigned),
                calculator.countLevel(students, RiskLevel.HIGH),
                calculator.countLevel(students, RiskLevel.MEDIUM),
                absent,
                late,
                calculator.points(statsRepository.sectionCourseAverages(sectionId)),
                gradeBandsOf(students),
                riskDistribution,
                students);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentPerformanceResponse> studentsAtRisk() {
        List<Long> sectionIds = scopedSections().stream().map(Section::getId).toList();
        if (sectionIds.isEmpty()) {
            return List.of();
        }
        return calculator.atRisk(
                calculator.evaluateAll(statsRepository.studentPerformance(sectionIds)),
                Integer.MAX_VALUE);
    }

    private List<ChartPoint> gradeBandsOf(List<StudentPerformanceResponse> students) {
        long c = 0;
        long b = 0;
        long a = 0;
        long ad = 0;
        for (StudentPerformanceResponse student : students) {
            Double average = student.averageScore();
            if (average == null) {
                continue;
            }
            if (average >= 18) {
                ad++;
            } else if (average >= 14) {
                a++;
            } else if (average >= 11) {
                b++;
            } else {
                c++;
            }
        }
        return List.of(
                new ChartPoint("C", c),
                new ChartPoint("B", b),
                new ChartPoint("A", a),
                new ChartPoint("AD", ad));
    }

    private List<Section> scopedSections() {
        Long yearId = academicYearService.requireActive().getId();
        AppUserDetails user = SecurityUtils.currentUser();
        List<Section> sections = sectionRepository.findByAcademicYear(yearId, true);
        if (user.getRoleCode().isAdministrative()) {
            return sections;
        }
        List<Long> own = courseAssignmentRepository.findActiveByTeacherAndYear(SecurityUtils.currentTeacherId(), yearId)
                .stream()
                .map(assignment -> assignment.getSection().getId())
                .distinct()
                .toList();
        return sections.stream().filter(section -> own.contains(section.getId())).toList();
    }

    private void assertInScope(Long sectionId) {
        boolean allowed = scopedSections().stream().anyMatch(section -> section.getId().equals(sectionId));
        if (!allowed) {
            throw new AccessDeniedOperationException("No tiene acceso al reporte de este salon");
        }
    }
}
