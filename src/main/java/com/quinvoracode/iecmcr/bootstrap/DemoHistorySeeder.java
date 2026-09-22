package com.quinvoracode.iecmcr.bootstrap;

import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.repository.AcademicPeriodRepository;
import com.quinvoracode.iecmcr.academic.repository.AcademicYearRepository;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceRecord;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSession;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSessionRepository;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Order(3)
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "demo-data", havingValue = "true")
public class DemoHistorySeeder implements ApplicationRunner {

    private static final int HISTORY_WEEKS = 6;
    private static final int MIN_EXISTING_SESSIONS = 20;

    private final AcademicYearRepository academicYearRepository;
    private final AcademicPeriodRepository academicPeriodRepository;
    private final SectionRepository sectionRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    private final Random random = new Random(20260921L);

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AcademicYear year = academicYearRepository.findFirstByStatusOrderByYearDesc(AcademicYearStatus.ACTIVE)
                .orElse(null);
        if (year == null) {
            return;
        }

        boolean seedAttendance = attendanceSessionRepository.count() < MIN_EXISTING_SESSIONS;
        boolean seedGrades = !assignmentRepository.existsByStatus(AssignmentStatus.CLOSED);
        if (!seedAttendance && !seedGrades) {
            return;
        }

        int sessions = 0;
        int graded = 0;
        for (Section section : sectionRepository.findByAcademicYear(year.getId(), true)) {
            List<Enrollment> enrollments = enrollmentRepository
                    .findBySectionAndStatus(section.getId(), EnrollmentStatus.ACTIVE);
            if (enrollments.isEmpty()) {
                continue;
            }
            for (CourseAssignment assignment : courseAssignmentRepository.findActiveBySectionId(section.getId())) {
                if (seedAttendance) {
                    sessions += seedAttendance(year, assignment, enrollments);
                }
                if (seedGrades) {
                    graded += seedGradedWork(year, assignment, enrollments);
                }
            }
        }
        log.info("Historial de demostracion generado: {} sesiones de asistencia, {} entregas calificadas",
                sessions, graded);
    }

    private int seedAttendance(AcademicYear year, CourseAssignment assignment, List<Enrollment> enrollments) {
        LocalDate today = LocalDate.now();
        int created = 0;
        for (ScheduleSlot slot : scheduleSlotRepository
                .findByCourseAssignmentIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(assignment.getId())) {
            LocalDate latest = today.with(TemporalAdjusters.previous(slot.getDayOfWeek()));
            for (int week = 0; week < HISTORY_WEEKS; week++) {
                LocalDate date = latest.minusWeeks(week);
                if (date.isBefore(year.getStartDate())) {
                    continue;
                }
                boolean exists = attendanceSessionRepository
                        .findByCourseAssignmentIdAndSessionDateAndStartTime(assignment.getId(), date, slot.getStartTime())
                        .isPresent();
                if (exists) {
                    continue;
                }

                OffsetDateTime takenAt = date.atTime(slot.getEndTime()).atZone(ZoneId.systemDefault()).toOffsetDateTime();
                AttendanceSession session = AttendanceSession.builder()
                        .courseAssignment(assignment)
                        .scheduleSlot(slot)
                        .sessionDate(date)
                        .startTime(slot.getStartTime())
                        .endTime(slot.getEndTime())
                        .status(AttendanceSessionStatus.TAKEN)
                        .takenBy(assignment.getTeacher())
                        .takenAt(takenAt)
                        .postWindowEdits(0)
                        .build();

                for (Enrollment enrollment : enrollments) {
                    AttendanceStatus status = attendanceFor(enrollment.getStudent());
                    session.getRecords().add(AttendanceRecord.builder()
                            .attendanceSession(session)
                            .student(enrollment.getStudent())
                            .status(status)
                            .minutesLate(status == AttendanceStatus.LATE ? 5 + random.nextInt(21) : null)
                            .markedAt(takenAt)
                            .build());
                }
                attendanceSessionRepository.save(session);
                created++;
            }
        }
        return created;
    }

    private int seedGradedWork(AcademicYear year, CourseAssignment assignment, List<Enrollment> enrollments) {
        LocalDate today = LocalDate.now();
        int graded = 0;
        String[] titles = {"Evaluacion diagnostica", "Practica calificada 1", "Trabajo de investigacion"};
        int[] startOffsets = {42, 28, 14};

        for (int index = 0; index < titles.length; index++) {
            LocalDate startDay = today.minusDays(startOffsets[index]);
            if (startDay.isBefore(year.getStartDate())) {
                continue;
            }
            OffsetDateTime start = startDay.atTime(8, 0).atZone(ZoneId.systemDefault()).toOffsetDateTime();
            OffsetDateTime due = start.plusDays(7);

            Assignment work = assignmentRepository.save(Assignment.builder()
                    .courseAssignment(assignment)
                    .academicPeriod(periodFor(year, startDay))
                    .title(titles[index] + " de " + assignment.getCourse().getName())
                    .description("Actividad evaluada del periodo.")
                    .type(AssignmentType.FILE_UPLOAD)
                    .maxScore(new BigDecimal("20.00"))
                    .startDate(start)
                    .dueDate(due)
                    .allowLate(false)
                    .latePenaltyPercent(BigDecimal.ZERO)
                    .status(AssignmentStatus.CLOSED)
                    .publishedAt(start)
                    .build());

            List<Submission> submissions = new ArrayList<>();
            for (Enrollment enrollment : enrollments) {
                Student student = enrollment.getStudent();
                Profile profile = profileOf(student);
                boolean delivered = random.nextDouble() < profile.deliveryProbability;
                submissions.add(Submission.builder()
                        .assignment(work)
                        .student(student)
                        .status(delivered ? SubmissionStatus.GRADED : SubmissionStatus.MISSING)
                        .submittedAt(delivered ? due.minusHours(1 + random.nextInt(72)) : null)
                        .score(delivered ? scoreFor(profile) : null)
                        .feedback(delivered ? "Revisado" : null)
                        .gradedAt(delivered ? due.plusDays(2) : null)
                        .gradedBy(delivered ? assignment.getTeacher() : null)
                        .late(false)
                        .build());
                if (delivered) {
                    graded++;
                }
            }
            submissionRepository.saveAll(submissions);
        }
        return graded;
    }

    private AttendanceStatus attendanceFor(Student student) {
        Profile profile = profileOf(student);
        double roll = random.nextDouble();
        if (roll < profile.present) {
            return AttendanceStatus.PRESENT;
        }
        if (roll < profile.present + profile.late) {
            return AttendanceStatus.LATE;
        }
        if (roll < profile.present + profile.late + profile.justified) {
            return AttendanceStatus.JUSTIFIED;
        }
        return AttendanceStatus.ABSENT;
    }

    private BigDecimal scoreFor(Profile profile) {
        double value = profile.meanScore + random.nextGaussian() * 2.3;
        double clamped = Math.max(0, Math.min(20, value));
        double halfPoints = Math.round(clamped * 2) / 2.0;
        return BigDecimal.valueOf(halfPoints).setScale(2, RoundingMode.HALF_UP);
    }

    private AcademicPeriod periodFor(AcademicYear year, LocalDate date) {
        return academicPeriodRepository
                .findFirstByAcademicYearIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(year.getId(), date, date)
                .orElse(null);
    }

    private Profile profileOf(Student student) {
        long id = student.getId();
        if (id % 7 == 0) {
            return Profile.AT_RISK;
        }
        if (id % 5 == 0) {
            return Profile.WATCH;
        }
        return Profile.REGULAR;
    }

    private enum Profile {
        REGULAR(0.86, 0.07, 0.02, 0.93, 15.2),
        WATCH(0.72, 0.12, 0.03, 0.78, 12.3),
        AT_RISK(0.55, 0.12, 0.04, 0.55, 9.4);

        private final double present;
        private final double late;
        private final double justified;
        private final double deliveryProbability;
        private final double meanScore;

        Profile(double present, double late, double justified, double deliveryProbability, double meanScore) {
            this.present = present;
            this.late = late;
            this.justified = justified;
            this.deliveryProbability = deliveryProbability;
            this.meanScore = meanScore;
        }
    }
}
