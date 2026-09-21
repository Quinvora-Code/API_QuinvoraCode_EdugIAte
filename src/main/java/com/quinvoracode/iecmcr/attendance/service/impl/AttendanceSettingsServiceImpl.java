package com.quinvoracode.iecmcr.attendance.service.impl;

import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsRequest;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsResponse;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;
import com.quinvoracode.iecmcr.attendance.mapper.AttendanceMapper;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSettingsRepository;
import com.quinvoracode.iecmcr.attendance.service.AttendanceSettingsService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AttendanceSettingsServiceImpl implements AttendanceSettingsService {

    private final AttendanceSettingsRepository attendanceSettingsRepository;
    private final AcademicYearService academicYearService;
    private final AttendanceMapper attendanceMapper;
    private final AuditService auditService;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public AttendanceSettingsResponse get(Long academicYearId) {
        return attendanceMapper.toResponse(resolve(academicYearId));
    }

    @Override
    @Transactional
    public AttendanceSettingsResponse getForActiveYear() {
        return get(academicYearService.requireActive().getId());
    }

    @Override
    @Transactional
    public AttendanceSettingsResponse update(Long academicYearId, AttendanceSettingsRequest request) {
        AttendanceSettings settings = resolve(academicYearId);
        settings.setLateToleranceMinutes(request.lateToleranceMinutes());
        settings.setEditWindowMinutes(request.editWindowMinutes());
        settings.setPostWindowEditLimit(request.postWindowEditLimit());
        settings.setAllowBackdatedSessions(request.allowBackdatedSessions());
        settings.setBackdateLimitDays(request.allowBackdatedSessions() ? request.backdateLimitDays() : 0);

        auditService.record("ATTENDANCE_SETTINGS_UPDATED", "AttendanceSettings", settings.getId(),
                "Ventana: %d min, ediciones posteriores: %d".formatted(
                        settings.getEditWindowMinutes(), settings.getPostWindowEditLimit()));
        return attendanceMapper.toResponse(settings);
    }

    @Override
    @Transactional
    public AttendanceSettings resolve(Long academicYearId) {
        return attendanceSettingsRepository.findByAcademicYearId(academicYearId)
                .orElseGet(() -> createDefaults(academicYearService.requireById(academicYearId)));
    }

    private AttendanceSettings createDefaults(AcademicYear year) {
        AppProperties.Attendance defaults = appProperties.attendance();
        return attendanceSettingsRepository.save(AttendanceSettings.builder()
                .academicYear(year)
                .lateToleranceMinutes(defaults.defaultGraceMinutes())
                .editWindowMinutes(defaults.defaultEditWindowMinutes())
                .postWindowEditLimit(defaults.defaultPostWindowEdits())
                .allowBackdatedSessions(false)
                .backdateLimitDays(0)
                .build());
    }
}
