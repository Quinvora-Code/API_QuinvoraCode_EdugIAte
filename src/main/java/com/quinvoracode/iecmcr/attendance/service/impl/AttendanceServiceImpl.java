package com.quinvoracode.iecmcr.attendance.service.impl;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceRecordRequest;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSessionResponse;
import com.quinvoracode.iecmcr.attendance.dto.OpenAttendanceSessionRequest;
import com.quinvoracode.iecmcr.attendance.dto.SaveAttendanceRequest;
import com.quinvoracode.iecmcr.attendance.dto.StudentAttendanceItemResponse;
import com.quinvoracode.iecmcr.attendance.dto.StudentAttendanceResponse;
import com.quinvoracode.iecmcr.attendance.dto.TeacherClassResponse;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceRecord;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSession;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSessionEdit;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceSessionStatus;
import com.quinvoracode.iecmcr.attendance.enums.AttendanceStatus;
import com.quinvoracode.iecmcr.attendance.mapper.AttendanceMapper;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceRecordRepository;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSessionEditRepository;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSessionRepository;
import com.quinvoracode.iecmcr.attendance.service.AttendanceService;
import com.quinvoracode.iecmcr.attendance.service.AttendanceSettingsService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.schedule.service.ScheduleService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private static final String STATE_DONE = "REALIZADO";
    private static final String STATE_IN_PROGRESS = "EN_CURSO";
    private static final String STATE_UPCOMING = "POR_EMPEZAR";

    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceSessionEditRepository attendanceSessionEditRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final CourseAssignmentService courseAssignmentService;
    private final ScheduleService scheduleService;
    private final AttendanceSettingsService attendanceSettingsService;
    private final AttendanceMapper attendanceMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClassResponse> classesOfDay(Long teacherId, LocalDate date) {
        LocalDate targetDate = date == null ? LocalDate.now() : date;
        List<ScheduleSlot> slots = scheduleService.teacherSlotsForDay(teacherId, targetDate.getDayOfWeek());

        Map<Long, AttendanceSession> sessionsBySlot = new HashMap<>();
        attendanceSessionRepository.findByTeacherAndDate(teacherId, targetDate).forEach(session -> {
            if (session.getScheduleSlot() != null) {
                sessionsBySlot.put(session.getScheduleSlot().getId(), session);
            }
        });

        LocalTime now = LocalTime.now();
        boolean isToday = targetDate.equals(LocalDate.now());

        return slots.stream().map(slot -> {
            AttendanceSession session = sessionsBySlot.get(slot.getId());
            boolean taken = session != null && session.getStatus() != AttendanceSessionStatus.OPEN;
            String state;
            if (!isToday) {
                state = targetDate.isBefore(LocalDate.now()) ? STATE_DONE : STATE_UPCOMING;
            } else if (now.isAfter(slot.getEndTime())) {
                state = STATE_DONE;
            } else if (now.isBefore(slot.getStartTime())) {
                state = STATE_UPCOMING;
            } else {
                state = STATE_IN_PROGRESS;
            }

            CourseAssignment assignment = slot.getCourseAssignment();
            return new TeacherClassResponse(
                    slot.getId(),
                    assignment.getId(),
                    assignment.getCourse().getId(),
                    assignment.getCourse().getName(),
                    assignment.getSection().getId(),
                    assignment.getSection().getDisplayName(),
                    assignment.getSection().getGrade().getName(),
                    slot.getRoom() != null ? slot.getRoom() : assignment.getSection().getRoom(),
                    slot.getFloor() != null ? slot.getFloor() : assignment.getSection().getFloor(),
                    targetDate,
                    slot.getStartTime(),
                    slot.getEndTime(),
                    session == null ? null : session.getId(),
                    taken,
                    state);
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClassResponse> myClassesOfDay(LocalDate date) {
        return classesOfDay(SecurityUtils.currentTeacherId(), date);
    }

    @Override
    @Transactional
    public AttendanceSessionResponse openSession(OpenAttendanceSessionRequest request) {
        Long teacherId = SecurityUtils.currentTeacherId();
        CourseAssignment assignment = courseAssignmentService
                .requireOwnedByTeacher(request.courseAssignmentId(), teacherId);

        AttendanceSettings settings = attendanceSettingsService
                .resolve(assignment.getSection().getAcademicYear().getId());
        validateSessionDate(request.sessionDate(), settings);

        ScheduleSlot slot = resolveSlot(request, assignment);
        LocalTime startTime = slot != null ? slot.getStartTime() : LocalTime.now().withSecond(0).withNano(0);
        LocalTime endTime = slot != null ? slot.getEndTime() : startTime.plusMinutes(45);

        AttendanceSession session = attendanceSessionRepository
                .findByCourseAssignmentIdAndSessionDateAndStartTime(assignment.getId(), request.sessionDate(), startTime)
                .orElseGet(() -> createSession(assignment, slot, request.sessionDate(), startTime, endTime));

        synchronizeRoster(session);
        return buildResponse(session, settings, teacherId);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSessionResponse getSession(Long sessionId) {
        AttendanceSession session = requireSession(sessionId);
        assertCanRead(session);
        AttendanceSettings settings = attendanceSettingsService
                .resolve(session.getCourseAssignment().getSection().getAcademicYear().getId());
        return buildResponse(session, settings, currentTeacherIdOrNull());
    }

    @Override
    @Transactional
    public AttendanceSessionResponse saveAttendance(Long sessionId, SaveAttendanceRequest request) {
        Long teacherId = SecurityUtils.currentTeacherId();
        attendanceSessionRepository.lockById(sessionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Sesion de asistencia", sessionId));
        AttendanceSession session = requireSession(sessionId);
        if (!session.getCourseAssignment().getTeacher().getId().equals(teacherId)) {
            throw new AccessDeniedOperationException("La sesion de asistencia no pertenece al docente autenticado");
        }

        AttendanceSettings settings = attendanceSettingsService
                .resolve(session.getCourseAssignment().getSection().getAcademicYear().getId());
        boolean withinLiveWindow = isWithinLiveWindow(session, settings);
        boolean firstRegistration = session.getStatus() == AttendanceSessionStatus.OPEN;

        if (!withinLiveWindow && !firstRegistration) {
            if (session.getPostWindowEdits() >= settings.getPostWindowEditLimit()) {
                throw new BusinessException(
                        "Se agoto el limite de %d modificacion(es) permitidas fuera del horario de clase"
                                .formatted(settings.getPostWindowEditLimit()));
            }
        }

        Map<Long, AttendanceRecord> currentRecords = new LinkedHashMap<>();
        attendanceRecordRepository.findBySessionId(sessionId)
                .forEach(record -> currentRecords.put(record.getStudent().getId(), record));

        int changed = 0;
        for (AttendanceRecordRequest item : request.records()) {
            AttendanceRecord record = currentRecords.get(item.studentId());
            if (record == null) {
                throw new BusinessException("El alumno indicado no pertenece al salon de esta clase");
            }
            Integer minutesLate = item.status() == AttendanceStatus.LATE ? item.minutesLate() : null;
            boolean statusChanged = record.getStatus() != item.status();
            boolean remarksChanged = !java.util.Objects.equals(record.getRemarks(), item.remarks());
            boolean minutesChanged = !java.util.Objects.equals(record.getMinutesLate(), minutesLate);

            if (statusChanged || remarksChanged || minutesChanged) {
                record.setStatus(item.status());
                record.setRemarks(item.remarks());
                record.setMinutesLate(minutesLate);
                record.setMarkedAt(OffsetDateTime.now());
                changed++;
            }
        }

        if (!withinLiveWindow && !firstRegistration && changed > 0) {
            session.setPostWindowEdits(session.getPostWindowEdits() + 1);
        }

        session.setStatus(AttendanceSessionStatus.TAKEN);
        session.setTakenBy(teacherRepository.getReferenceById(teacherId));
        session.setTakenAt(OffsetDateTime.now());

        attendanceSessionEditRepository.save(AttendanceSessionEdit.builder()
                .attendanceSession(session)
                .editedBy(userRepository.getReferenceById(SecurityUtils.currentUserId()))
                .withinWindow(withinLiveWindow)
                .changedRecords(changed)
                .reason(request.reason())
                .createdAt(OffsetDateTime.now())
                .build());

        auditService.record("ATTENDANCE_SAVED", "AttendanceSession", sessionId,
                "%d registros modificados (%s)".formatted(changed, withinLiveWindow ? "en clase" : "fuera de horario"));

        return buildResponse(session, settings, teacherId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AttendanceSessionResponse> history(Long courseAssignmentId, LocalDate from, LocalDate to,
                                                           Pageable pageable) {
        CourseAssignment assignment = courseAssignmentService.require(courseAssignmentId);
        assertCanReadAssignment(assignment);
        AttendanceSettings settings = attendanceSettingsService
                .resolve(assignment.getSection().getAcademicYear().getId());
        Long teacherId = currentTeacherIdOrNull();

        return PageResponse.from(
                attendanceSessionRepository.findByCourseAssignment(courseAssignmentId, from, to, pageable),
                session -> buildResponse(session, settings, teacherId));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentAttendanceResponse studentAttendance(Long studentId, Long courseAssignmentId,
                                                       LocalDate from, LocalDate to) {
        List<AttendanceRecord> records = attendanceRecordRepository
                .findByStudent(studentId, courseAssignmentId, from, to);

        List<StudentAttendanceItemResponse> items = records.stream()
                .map(record -> new StudentAttendanceItemResponse(
                        record.getId(),
                        record.getAttendanceSession().getCourseAssignment().getId(),
                        record.getAttendanceSession().getCourseAssignment().getCourse().getName(),
                        record.getAttendanceSession().getSessionDate(),
                        record.getAttendanceSession().getStartTime(),
                        record.getStatus(),
                        record.getMinutesLate(),
                        record.getRemarks()))
                .toList();

        String studentName = records.isEmpty()
                ? null
                : records.getFirst().getStudent().getPerson().getListingName();

        return new StudentAttendanceResponse(studentId, studentName, attendanceMapper.summarize(records), items);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentAttendanceResponse myAttendance(Long courseAssignmentId, LocalDate from, LocalDate to) {
        return studentAttendance(SecurityUtils.currentStudentId(), courseAssignmentId, from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public long pendingSessionsToday(Long teacherId) {
        LocalDate today = LocalDate.now();
        long scheduled = scheduleService.teacherSlotsForDay(teacherId, today.getDayOfWeek()).size();
        long taken = attendanceSessionRepository.countByCourseAssignmentTeacherIdAndSessionDateAndStatus(
                teacherId, today, AttendanceSessionStatus.TAKEN);
        return Math.max(0, scheduled - taken);
    }

    private AttendanceSession createSession(CourseAssignment assignment, ScheduleSlot slot, LocalDate date,
                                            LocalTime startTime, LocalTime endTime) {
        return attendanceSessionRepository.save(AttendanceSession.builder()
                .courseAssignment(assignment)
                .scheduleSlot(slot)
                .sessionDate(date)
                .startTime(startTime)
                .endTime(endTime)
                .status(AttendanceSessionStatus.OPEN)
                .postWindowEdits(0)
                .build());
    }

    private void synchronizeRoster(AttendanceSession session) {
        List<Enrollment> enrollments = enrollmentRepository.findBySectionAndStatus(
                session.getCourseAssignment().getSection().getId(), EnrollmentStatus.ACTIVE);
        Set<Long> existingStudentIds = new HashSet<>(attendanceRecordRepository.findStudentIdsBySessionId(session.getId()));

        List<AttendanceRecord> missing = new ArrayList<>();
        for (Enrollment enrollment : enrollments) {
            Student student = enrollment.getStudent();
            if (!existingStudentIds.contains(student.getId())) {
                missing.add(AttendanceRecord.builder()
                        .attendanceSession(session)
                        .student(student)
                        .status(AttendanceStatus.PRESENT)
                        .markedAt(OffsetDateTime.now())
                        .build());
            }
        }
        if (!missing.isEmpty()) {
            attendanceRecordRepository.saveAll(missing);
        }
    }

    private AttendanceSessionResponse buildResponse(AttendanceSession session, AttendanceSettings settings,
                                                    Long teacherId) {
        return buildResponse(session, settings, teacherId, attendanceRecordRepository.findBySessionId(session.getId()));
    }

    private AttendanceSessionResponse buildResponse(AttendanceSession session, AttendanceSettings settings,
                                                    Long teacherId, List<AttendanceRecord> records) {
        boolean withinLiveWindow = isWithinLiveWindow(session, settings);
        boolean owner = teacherId != null && session.getCourseAssignment().getTeacher().getId().equals(teacherId);
        int remaining = Math.max(0, settings.getPostWindowEditLimit() - session.getPostWindowEdits());
        boolean editable = owner && (withinLiveWindow
                || session.getStatus() == AttendanceSessionStatus.OPEN
                || remaining > 0);

        return attendanceMapper.toResponse(session, records, editable, withinLiveWindow,
                withinLiveWindow ? null : remaining, editWindowEnd(session, settings));
    }

    private boolean isWithinLiveWindow(AttendanceSession session, AttendanceSettings settings) {
        return OffsetDateTime.now().isBefore(editWindowEnd(session, settings));
    }

    private OffsetDateTime editWindowEnd(AttendanceSession session, AttendanceSettings settings) {
        ZoneId zone = ZoneId.systemDefault();
        return session.getSessionDate().atTime(session.getEndTime()).atZone(zone).toOffsetDateTime()
                .plusMinutes(settings.getEditWindowMinutes());
    }

    private void validateSessionDate(LocalDate sessionDate, AttendanceSettings settings) {
        LocalDate today = LocalDate.now();
        if (sessionDate.isAfter(today)) {
            throw new BusinessException("No se puede registrar asistencia de una fecha futura");
        }
        if (sessionDate.isBefore(today)) {
            if (!settings.isAllowBackdatedSessions()) {
                throw new BusinessException("El registro retroactivo de asistencias no esta habilitado");
            }
            if (sessionDate.isBefore(today.minusDays(settings.getBackdateLimitDays()))) {
                throw new BusinessException("Solo se permite registrar hasta %d dia(s) hacia atras"
                        .formatted(settings.getBackdateLimitDays()));
            }
        }
    }

    private ScheduleSlot resolveSlot(OpenAttendanceSessionRequest request, CourseAssignment assignment) {
        if (request.scheduleSlotId() != null) {
            ScheduleSlot slot = scheduleSlotRepository.findById(request.scheduleSlotId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Bloque horario", request.scheduleSlotId()));
            if (!slot.getCourseAssignment().getId().equals(assignment.getId())) {
                throw new BusinessException("El bloque horario no corresponde al curso indicado");
            }
            return slot;
        }
        return scheduleSlotRepository
                .findByCourseAssignmentIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(assignment.getId()).stream()
                .filter(slot -> slot.getDayOfWeek() == request.sessionDate().getDayOfWeek())
                .findFirst()
                .orElse(null);
    }

    private void assertCanRead(AttendanceSession session) {
        assertCanReadAssignment(session.getCourseAssignment());
    }

    private void assertCanReadAssignment(CourseAssignment assignment) {
        AppUserDetails user = SecurityUtils.currentUser();
        if (user.getRoleCode().isAdministrative()) {
            return;
        }
        if (user.getTeacherId() != null && assignment.getTeacher().getId().equals(user.getTeacherId())) {
            return;
        }
        throw new AccessDeniedOperationException("No tiene acceso a las asistencias de este curso");
    }

    private Long currentTeacherIdOrNull() {
        return Optional.ofNullable(SecurityUtils.currentUserOrNull())
                .map(AppUserDetails::getTeacherId)
                .orElse(null);
    }

    private AttendanceSession requireSession(Long sessionId) {
        return attendanceSessionRepository.findDetailedById(sessionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Sesion de asistencia", sessionId));
    }
}
