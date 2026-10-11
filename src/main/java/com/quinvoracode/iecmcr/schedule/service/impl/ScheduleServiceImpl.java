package com.quinvoracode.iecmcr.schedule.service.impl;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.academic.service.CourseAssignmentService;
import com.quinvoracode.iecmcr.academic.service.SectionService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.dashboard.service.support.SectionSnapshots;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.service.EnrollmentService;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotRequest;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.dto.WeeklyScheduleResponse;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import com.quinvoracode.iecmcr.schedule.mapper.ScheduleMapper;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.schedule.service.ScheduleService;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private static final LocalTime EARLIEST = LocalTime.of(6, 0);
    private static final LocalTime LATEST = LocalTime.of(22, 0);

    private final ScheduleSlotRepository scheduleSlotRepository;
    private final CourseAssignmentService courseAssignmentService;
    private final SectionService sectionService;
    private final TeacherService teacherService;
    private final EnrollmentService enrollmentService;
    private final AcademicYearService academicYearService;
    private final ScheduleMapper scheduleMapper;
    private final AuditService auditService;
    private final SectionSnapshots sectionSnapshots;

    @Override
    @Transactional(readOnly = true)
    public WeeklyScheduleResponse bySection(Long sectionId) {
        Section section = sectionService.require(sectionId);
        List<ScheduleSlot> slots = scheduleSlotRepository.findBySection(sectionId);
        return new WeeklyScheduleResponse(
                section.getId(),
                section.getDisplayName(),
                null,
                null,
                section.getAcademicYear().getYear(),
                scheduleMapper.toWeek(slots));
    }

    @Override
    @Transactional(readOnly = true)
    public WeeklyScheduleResponse byTeacher(Long teacherId, Long academicYearId) {
        Teacher teacher = teacherService.require(teacherId);
        Long yearId = academicYearId == null ? academicYearService.requireActive().getId() : academicYearId;
        List<ScheduleSlot> slots = scheduleSlotRepository.findByTeacherAndYear(teacherId, yearId);
        return new WeeklyScheduleResponse(
                null,
                null,
                teacher.getId(),
                teacher.getPerson().getFullName(),
                academicYearService.requireById(yearId).getYear(),
                scheduleMapper.toWeek(slots));
    }

    @Override
    @Transactional(readOnly = true)
    public WeeklyScheduleResponse forCurrentTeacher() {
        return byTeacher(SecurityUtils.currentTeacherId(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public WeeklyScheduleResponse forCurrentStudent() {
        Enrollment enrollment = enrollmentService.requireActiveEnrollmentForCurrentStudent();
        Section section = enrollment.getSection();
        return new WeeklyScheduleResponse(
                section.getId(),
                section.getDisplayName(),
                null,
                null,
                enrollment.getAcademicYear().getYear(),
                scheduleMapper.week(sectionSnapshots.scheduleOf(section.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleSlotResponse> teacherDay(Long teacherId, DayOfWeek day) {
        return teacherSlotsForDay(teacherId, day).stream().map(scheduleMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleSlot> teacherSlotsForDay(Long teacherId, DayOfWeek day) {
        Long academicYearId = academicYearService.requireActive().getId();
        return scheduleSlotRepository.findByTeacherAndDay(teacherId, day, academicYearId);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_SCHEDULE, allEntries = true)
    public ScheduleSlotResponse create(ScheduleSlotRequest request) {
        CourseAssignment assignment = courseAssignmentService.require(request.courseAssignmentId());
        validate(assignment, request, null);

        ScheduleSlot slot = ScheduleSlot.builder()
                .courseAssignment(assignment)
                .dayOfWeek(request.dayOfWeek())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .room(request.room())
                .floor(request.floor())
                .active(true)
                .build();
        scheduleSlotRepository.save(slot);

        auditService.record("SCHEDULE_SLOT_CREATED", "ScheduleSlot", slot.getId(),
                "%s %s %s-%s".formatted(assignment.getSection().getDisplayName(),
                        request.dayOfWeek(), request.startTime(), request.endTime()));
        return scheduleMapper.toResponse(slot);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_SCHEDULE, allEntries = true)
    public ScheduleSlotResponse update(Long slotId, ScheduleSlotRequest request) {
        ScheduleSlot slot = require(slotId);
        CourseAssignment assignment = courseAssignmentService.require(request.courseAssignmentId());
        validate(assignment, request, slotId);

        slot.setCourseAssignment(assignment);
        slot.setDayOfWeek(request.dayOfWeek());
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        slot.setRoom(request.room());
        slot.setFloor(request.floor());

        auditService.record("SCHEDULE_SLOT_UPDATED", "ScheduleSlot", slotId, "Se actualizo el bloque horario");
        return scheduleMapper.toResponse(slot);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SECTION_SCHEDULE, allEntries = true)
    public void delete(Long slotId) {
        ScheduleSlot slot = require(slotId);
        slot.setActive(false);
        auditService.record("SCHEDULE_SLOT_DELETED", "ScheduleSlot", slotId, "Se elimino el bloque horario");
    }

    private void validate(CourseAssignment assignment, ScheduleSlotRequest request, Long excludeId) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessException("La hora de fin debe ser posterior a la hora de inicio");
        }
        if (request.startTime().isBefore(EARLIEST) || request.endTime().isAfter(LATEST)) {
            throw new BusinessException("El horario debe estar entre las 06:00 y las 22:00");
        }

        List<ScheduleSlot> sectionOverlaps = scheduleSlotRepository.findSectionOverlaps(
                assignment.getSection().getId(), request.dayOfWeek(),
                request.startTime(), request.endTime(), excludeId);
        if (!sectionOverlaps.isEmpty()) {
            throw new BusinessException("El salon ya tiene una clase programada en ese horario");
        }

        List<ScheduleSlot> teacherOverlaps = scheduleSlotRepository.findTeacherOverlaps(
                assignment.getTeacher().getId(), assignment.getSection().getAcademicYear().getId(),
                request.dayOfWeek(), request.startTime(), request.endTime(), excludeId);
        if (!teacherOverlaps.isEmpty()) {
            throw new BusinessException("El docente ya tiene una clase programada en ese horario");
        }
    }

    private ScheduleSlot require(Long slotId) {
        return scheduleSlotRepository.findById(slotId)
                .orElseThrow(() -> ResourceNotFoundException.of("Bloque horario", slotId));
    }
}
