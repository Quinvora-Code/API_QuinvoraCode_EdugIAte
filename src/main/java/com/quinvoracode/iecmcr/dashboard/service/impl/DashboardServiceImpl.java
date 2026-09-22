package com.quinvoracode.iecmcr.dashboard.service.impl;

import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.academic.repository.CourseRepository;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.mapper.AssignmentMapper;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSummaryResponse;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceRecordRepository;
import com.quinvoracode.iecmcr.attendance.service.AttendanceService;
import com.quinvoracode.iecmcr.audit.dto.AuditLogResponse;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.dashboard.dto.AdminDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.AssignmentProgressResponse;
import com.quinvoracode.iecmcr.dashboard.dto.AttendanceOverviewResponse;
import com.quinvoracode.iecmcr.dashboard.dto.ChartPoint;
import com.quinvoracode.iecmcr.dashboard.dto.RiskLevel;
import com.quinvoracode.iecmcr.dashboard.dto.SectionOccupancyResponse;
import com.quinvoracode.iecmcr.dashboard.dto.StudentDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.dashboard.dto.SubmissionOverviewResponse;
import com.quinvoracode.iecmcr.dashboard.dto.TeacherDashboardResponse;
import com.quinvoracode.iecmcr.dashboard.repository.DashboardStatsRepository;
import com.quinvoracode.iecmcr.dashboard.repository.projection.SubmissionTotalsView;
import com.quinvoracode.iecmcr.dashboard.service.DashboardService;
import com.quinvoracode.iecmcr.dashboard.service.support.PerformanceCalculator;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.mapper.ScheduleMapper;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.student.repository.StudentRepository;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import com.quinvoracode.iecmcr.teacher.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final int ANNOUNCEMENT_LIMIT = 5;
    private static final int UPCOMING_DAYS = 7;
    private static final int RISK_LIMIT = 8;
    private static final int TREND_WEEKS = 8;
    private static final int TREND_DAYS = 30;

    private static final Map<String, String> GENDER_LABELS = Map.of(
            "MASCULINO", "Masculino",
            "FEMENINO", "Femenino",
            "OTRO", "Otro",
            "SIN_DATO", "Sin dato");

    private final SubmissionRepository submissionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AssignmentRepository assignmentRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SectionRepository sectionRepository;
    private final CourseRepository courseRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final DashboardStatsRepository statsRepository;
    private final EnrollmentService enrollmentService;
    private final AttendanceService attendanceService;
    private final AnnouncementService announcementService;
    private final AcademicYearService academicYearService;
    private final TeacherService teacherService;
    private final AuditService auditService;
    private final AssignmentMapper assignmentMapper;
    private final ScheduleMapper scheduleMapper;
    private final PerformanceCalculator calculator;

    @Override
    @Transactional(readOnly = true)
    public StudentDashboardResponse studentDashboard() {
        Long studentId = SecurityUtils.currentStudentId();
        Enrollment enrollment = enrollmentService.requireActiveEnrollment(studentId);
        Section section = enrollment.getSection();
        Long yearId = enrollment.getAcademicYear().getId();
        LocalDate today = LocalDate.now();

        Map<SubmissionStatus, Long> statuses = new EnumMap<>(SubmissionStatus.class);
        submissionRepository.summarizeStatusesByStudent(studentId).forEach(row ->
                statuses.put((SubmissionStatus) row[0], ((Number) row[1]).longValue()));

        long total = statuses.values().stream().mapToLong(Long::longValue).sum();
        long pending = statuses.getOrDefault(SubmissionStatus.PENDING, 0L);
        long submitted = statuses.getOrDefault(SubmissionStatus.SUBMITTED, 0L)
                + statuses.getOrDefault(SubmissionStatus.GRADED, 0L)
                + statuses.getOrDefault(SubmissionStatus.RETURNED, 0L);
        long missing = statuses.getOrDefault(SubmissionStatus.MISSING, 0L);

        List<StudentPerformanceResponse> classmates = calculator.evaluateAll(
                statsRepository.studentPerformance(List.of(section.getId())));
        StudentPerformanceResponse own = classmates.stream()
                .filter(row -> row.studentId().equals(studentId))
                .findFirst()
                .orElse(null);

        List<ScheduleSlotResponse> todayClasses = scheduleSlotRepository.findBySection(section.getId()).stream()
                .filter(slot -> slot.getDayOfWeek() == today.getDayOfWeek())
                .map(scheduleMapper::toResponse)
                .toList();

        OffsetDateTime now = OffsetDateTime.now();
        List<AssignmentResponse> upcoming = assignmentRepository
                .findUpcomingForSection(section.getId(), now, now.plusDays(UPCOMING_DAYS)).stream()
                .map(assignment -> assignmentMapper.toResponse(assignment, List.of(), false, null))
                .toList();

        return new StudentDashboardResponse(
                enrollment.getStudent().getPerson().getFullName(),
                section.getDisplayName(),
                enrollment.getAcademicYear().getYear(),
                total,
                pending,
                submitted,
                missing,
                calculator.rate(submitted, total),
                attendanceSummary(studentId, yearId),
                submissionRepository.countApprovedByStudent(studentId),
                submissionRepository.countFailedByStudent(studentId),
                own == null ? null : own.averageScore(),
                calculator.average(classmates, StudentPerformanceResponse::averageScore),
                calculator.points(statsRepository.studentWeeklyAttendance(studentId, today.minusWeeks(TREND_WEEKS))),
                calculator.points(statsRepository.studentCourseAverages(studentId, yearId)),
                calculator.gradeBands(statsRepository.studentGradeBands(studentId, yearId)),
                own,
                todayClasses,
                upcoming,
                announcementService.latestForCurrentUser(ANNOUNCEMENT_LIMIT));
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherDashboardResponse teacherDashboard() {
        Long teacherId = SecurityUtils.currentTeacherId();
        AcademicYear year = academicYearService.requireActive();
        LocalDate today = LocalDate.now();

        List<CourseAssignment> assignments = courseAssignmentRepository.findActiveByTeacherAndYear(teacherId, year.getId());
        List<Long> sectionIds = assignments.stream().map(item -> item.getSection().getId()).distinct().toList();
        long students = sectionIds.stream()
                .mapToLong(sectionId -> enrollmentRepository.countBySectionIdAndStatus(sectionId, EnrollmentStatus.ACTIVE))
                .sum();

        List<StudentPerformanceResponse> performance = sectionIds.isEmpty()
                ? List.of()
                : calculator.evaluateAll(statsRepository.studentPerformance(sectionIds));

        List<AssignmentProgressResponse> progress = statsRepository.teacherAssignmentProgress(teacherId, year.getId())
                .stream()
                .map(view -> new AssignmentProgressResponse(
                        view.getLabel(),
                        view.getCourse(),
                        view.getSubmitted().longValue(),
                        view.getGraded().longValue(),
                        view.getPending().longValue()))
                .toList();

        return new TeacherDashboardResponse(
                teacherService.require(teacherId).getPerson().getFullName(),
                year.getYear(),
                assignments.size(),
                sectionIds.size(),
                students,
                assignmentRepository.countByTeacherAndStatus(teacherId, AssignmentStatus.PUBLISHED),
                assignmentRepository.countByTeacherAndStatus(teacherId, AssignmentStatus.DRAFT),
                submissionRepository.countPendingReviewByTeacher(teacherId),
                attendanceService.pendingSessionsToday(teacherId),
                calculator.rate(statsRepository.teacherAttendanceTotals(teacherId, year.getId())),
                roundOrNull(statsRepository.teacherAverageScore(teacherId, year.getId())),
                calculator.countLevel(performance, RiskLevel.HIGH),
                calculator.countLevel(performance, RiskLevel.MEDIUM),
                calculator.points(statsRepository.teacherSectionAttendance(teacherId, year.getId())),
                calculator.points(statsRepository.teacherDailyAttendance(teacherId, today.minusDays(TREND_DAYS))),
                calculator.gradeBands(statsRepository.teacherGradeBands(teacherId, year.getId())),
                progress,
                calculator.atRisk(performance, RISK_LIMIT),
                attendanceService.classesOfDay(teacherId, today),
                announcementService.latestForCurrentUser(ANNOUNCEMENT_LIMIT));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse adminDashboard() {
        AcademicYear year = academicYearService.requireActive();
        Long yearId = year.getId();
        LocalDate today = LocalDate.now();

        List<Section> sections = sectionRepository.findByAcademicYear(yearId, true);
        List<Long> sectionIds = sections.stream().map(Section::getId).toList();

        List<SectionOccupancyResponse> occupancy = sections.stream()
                .map(section -> {
                    long enrolled = enrollmentRepository.countBySectionIdAndStatus(section.getId(), EnrollmentStatus.ACTIVE);
                    return new SectionOccupancyResponse(
                            section.getId(),
                            section.getDisplayName(),
                            section.getGrade().getName(),
                            section.getCapacity(),
                            enrolled,
                            calculator.rate(enrolled, section.getCapacity()));
                })
                .toList();

        List<StudentPerformanceResponse> performance = sectionIds.isEmpty()
                ? List.of()
                : calculator.evaluateAll(statsRepository.studentPerformance(sectionIds));

        List<ChartPoint> gender = statsRepository.genderDistribution(yearId).stream()
                .map(view -> new ChartPoint(
                        GENDER_LABELS.getOrDefault(view.getLabel(), view.getLabel()),
                        view.getValue().doubleValue()))
                .toList();

        return new AdminDashboardResponse(
                year.getYear(),
                year.getStatus().name(),
                studentRepository.countByStatus(StudentStatus.ACTIVE),
                studentRepository.countByStatus(StudentStatus.INACTIVE),
                teacherRepository.countByStatus(TeacherStatus.ACTIVE),
                sections.size(),
                courseRepository.countByActiveTrue(),
                enrollmentRepository.countByAcademicYearIdAndStatus(yearId, EnrollmentStatus.ACTIVE),
                announcementRepository.countByStatus(AnnouncementStatus.PUBLISHED),
                userRepository.count(),
                calculator.average(performance, StudentPerformanceResponse::averageScore),
                calculator.countLevel(performance, RiskLevel.HIGH),
                calculator.countLevel(performance, RiskLevel.MEDIUM),
                attendanceOverview(yearId, today),
                submissionOverview(statsRepository.submissionTotals(yearId)),
                calculator.points(statsRepository.institutionDailyAttendance(yearId, today.minusDays(TREND_DAYS))),
                calculator.points(statsRepository.attendanceByGrade(yearId)),
                calculator.points(statsRepository.enrollmentByGrade(yearId)),
                gender,
                calculator.gradeBands(statsRepository.institutionGradeBands(yearId)),
                calculator.points(statsRepository.teacherWorkload(yearId)),
                occupancy,
                calculator.atRisk(performance, RISK_LIMIT),
                recentActivity(),
                announcementService.latestForCurrentUser(ANNOUNCEMENT_LIMIT));
    }

    private AttendanceOverviewResponse attendanceOverview(Long yearId, LocalDate today) {
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lastWeekStart = weekStart.minusWeeks(1);
        LocalDate lastWeekEnd = weekStart.minusDays(1);

        Double todayRate = calculator.rate(statsRepository.institutionAttendanceBetween(yearId, today, today));
        Double thisWeek = calculator.rate(statsRepository.institutionAttendanceBetween(yearId, weekStart, today));
        Double lastWeek = calculator.rate(statsRepository.institutionAttendanceBetween(yearId, lastWeekStart, lastWeekEnd));
        Double delta = thisWeek == null || lastWeek == null ? null : calculator.round(thisWeek - lastWeek);

        return new AttendanceOverviewResponse(
                todayRate,
                thisWeek,
                lastWeek,
                delta,
                statsRepository.scheduledSlotsOn(yearId, today.getDayOfWeek().name()),
                statsRepository.sessionsTakenOn(yearId, today));
    }

    private SubmissionOverviewResponse submissionOverview(SubmissionTotalsView totals) {
        long total = totals == null || totals.getTotal() == null ? 0 : totals.getTotal().longValue();
        long delivered = totals == null || totals.getDelivered() == null ? 0 : totals.getDelivered().longValue();
        long graded = totals == null || totals.getGraded() == null ? 0 : totals.getGraded().longValue();
        return new SubmissionOverviewResponse(
                total,
                delivered,
                graded,
                calculator.rate(delivered, total),
                calculator.rate(graded, delivered));
    }

    private List<AuditLogResponse> recentActivity() {
        if (!SecurityUtils.hasRole(RoleCode.DIRECTOR)) {
            return List.of();
        }
        return auditService.search(null, null, null, null,
                PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"))).content();
    }

    private Double roundOrNull(Double value) {
        return value == null ? null : calculator.round(value);
    }

    private AttendanceSummaryResponse attendanceSummary(Long studentId, Long academicYearId) {
        Map<AttendanceStatus, Long> counts = new EnumMap<>(AttendanceStatus.class);
        attendanceRecordRepository.summarizeByStudent(studentId, academicYearId).forEach(row ->
                counts.put((AttendanceStatus) row[0], ((Number) row[1]).longValue()));

        return AttendanceSummaryResponse.of(
                counts.getOrDefault(AttendanceStatus.PRESENT, 0L),
                counts.getOrDefault(AttendanceStatus.LATE, 0L),
                counts.getOrDefault(AttendanceStatus.ABSENT, 0L),
                counts.getOrDefault(AttendanceStatus.JUSTIFIED, 0L));
    }
}
