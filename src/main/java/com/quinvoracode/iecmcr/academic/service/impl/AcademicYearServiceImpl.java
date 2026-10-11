package com.quinvoracode.iecmcr.academic.service.impl;

import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicPeriodResponse;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearRequest;
import com.quinvoracode.iecmcr.academic.dto.AcademicYearResponse;
import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.AcademicPeriodRepository;
import com.quinvoracode.iecmcr.academic.repository.AcademicYearRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSettingsRepository;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class AcademicYearServiceImpl implements AcademicYearService {

    private final AcademicYearRepository academicYearRepository;
    private final AcademicPeriodRepository academicPeriodRepository;
    private final AttendanceSettingsRepository attendanceSettingsRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AcademicMapper academicMapper;
    private final AuditService auditService;
    private final AppProperties appProperties;

    @Override
    @Transactional(readOnly = true)
    public List<AcademicYearResponse> list() {
        return academicYearRepository.findAllByOrderByYearDesc().stream()
                .map(year -> academicMapper.toResponse(year,
                        academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicYearResponse get(Long academicYearId) {
        AcademicYear year = requireById(academicYearId);
        return academicMapper.toResponse(year,
                academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicYearResponse getActive() {
        AcademicYear year = requireActive();
        return academicMapper.toResponse(year,
                academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()));
    }

    @Override
    @Transactional
    public AcademicYearResponse create(AcademicYearRequest request) {
        if (academicYearRepository.existsByYear(request.year())) {
            throw new ConflictException("El anio academico " + request.year() + " ya existe");
        }
        validateRange(request.startDate(), request.endDate());

        AcademicYear year = AcademicYear.builder()
                .year(request.year())
                .name(request.name() == null || request.name().isBlank()
                        ? "Anio Academico " + request.year()
                        : request.name().trim())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .status(AcademicYearStatus.PLANNING)
                .build();
        academicYearRepository.save(year);
        createDefaultAttendanceSettings(year);

        auditService.record("ACADEMIC_YEAR_CREATED", "AcademicYear", year.getId(),
                "Se creo el anio academico " + year.getYear());
        return academicMapper.toResponse(year, List.of());
    }

    @Override
    @Transactional
    public AcademicYearResponse update(Long academicYearId, AcademicYearRequest request) {
        AcademicYear year = requireById(academicYearId);
        if (year.getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessException("No se puede modificar un anio academico cerrado");
        }
        if (!year.getYear().equals(request.year()) && academicYearRepository.existsByYear(request.year())) {
            throw new ConflictException("El anio academico " + request.year() + " ya existe");
        }
        validateRange(request.startDate(), request.endDate());

        year.setYear(request.year());
        year.setName(request.name() == null || request.name().isBlank()
                ? "Anio Academico " + request.year()
                : request.name().trim());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());

        auditService.record("ACADEMIC_YEAR_UPDATED", "AcademicYear", year.getId(),
                "Se actualizo el anio academico " + year.getYear());
        return academicMapper.toResponse(year,
                academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public AcademicYearResponse activate(Long academicYearId) {
        AcademicYear year = requireById(academicYearId);
        if (year.getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessException("No se puede activar un anio academico cerrado");
        }
        academicYearRepository.findFirstByStatusOrderByYearDesc(AcademicYearStatus.ACTIVE)
                .filter(active -> !active.getId().equals(year.getId()))
                .ifPresent(active -> {
                    active.setStatus(AcademicYearStatus.CLOSED);
                    enrollmentRepository.closeActiveEnrollments(active.getId());
                });

        year.setStatus(AcademicYearStatus.ACTIVE);
        createDefaultAttendanceSettings(year);

        auditService.record("ACADEMIC_YEAR_ACTIVATED", "AcademicYear", year.getId(),
                "Se activo el anio academico " + year.getYear());
        return academicMapper.toResponse(year,
                academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public AcademicYearResponse close(Long academicYearId) {
        AcademicYear year = requireById(academicYearId);
        year.setStatus(AcademicYearStatus.CLOSED);
        enrollmentRepository.closeActiveEnrollments(academicYearId);
        auditService.record("ACADEMIC_YEAR_CLOSED", "AcademicYear", year.getId(),
                "Se cerro el anio academico " + year.getYear());
        return academicMapper.toResponse(year,
                academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()));
    }

    @Override
    @Transactional
    public AcademicPeriodResponse addPeriod(Long academicYearId, AcademicPeriodRequest request) {
        AcademicYear year = requireById(academicYearId);
        if (academicPeriodRepository.existsByAcademicYearIdAndOrdinal(academicYearId, request.ordinal())) {
            throw new ConflictException("Ya existe un periodo con el orden " + request.ordinal());
        }
        validateRange(request.startDate(), request.endDate());
        validateWithinYear(year, request.startDate(), request.endDate());

        AcademicPeriod period = AcademicPeriod.builder()
                .academicYear(year)
                .name(request.name().trim())
                .ordinal(request.ordinal())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .build();
        academicPeriodRepository.save(period);
        return academicMapper.toResponse(period);
    }

    @Override
    @Transactional
    public AcademicPeriodResponse updatePeriod(Long periodId, AcademicPeriodRequest request) {
        AcademicPeriod period = academicPeriodRepository.findById(periodId)
                .orElseThrow(() -> ResourceNotFoundException.of("Periodo academico", periodId));
        validateRange(request.startDate(), request.endDate());
        validateWithinYear(period.getAcademicYear(), request.startDate(), request.endDate());

        period.setName(request.name().trim());
        period.setOrdinal(request.ordinal());
        period.setStartDate(request.startDate());
        period.setEndDate(request.endDate());
        return academicMapper.toResponse(period);
    }

    @Override
    @Transactional
    public void deletePeriod(Long periodId) {
        AcademicPeriod period = academicPeriodRepository.findById(periodId)
                .orElseThrow(() -> ResourceNotFoundException.of("Periodo academico", periodId));
        academicPeriodRepository.delete(period);
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicYear requireActive() {
        return academicYearRepository.findFirstByStatusOrderByYearDesc(AcademicYearStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException("No existe un anio academico activo configurado"));
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicYear requireById(Long academicYearId) {
        return academicYearRepository.findById(academicYearId)
                .orElseThrow(() -> ResourceNotFoundException.of("Anio academico", academicYearId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findPeriodIdFor(Long academicYearId, LocalDate date) {
        return academicPeriodRepository
                .findFirstByAcademicYearIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(academicYearId, date, date)
                .map(AcademicPeriod::getId);
    }

    private void createDefaultAttendanceSettings(AcademicYear year) {
        if (attendanceSettingsRepository.findByAcademicYearId(year.getId()).isPresent()) {
            return;
        }
        AppProperties.Attendance defaults = appProperties.attendance();
        attendanceSettingsRepository.save(AttendanceSettings.builder()
                .academicYear(year)
                .lateToleranceMinutes(defaults.defaultGraceMinutes())
                .editWindowMinutes(defaults.defaultEditWindowMinutes())
                .postWindowEditLimit(defaults.defaultPostWindowEdits())
                .allowBackdatedSessions(false)
                .backdateLimitDays(0)
                .build());
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (!end.isAfter(start)) {
            throw new BusinessException("La fecha de fin debe ser posterior a la fecha de inicio");
        }
    }

    private void validateWithinYear(AcademicYear year, LocalDate start, LocalDate end) {
        if (start.isBefore(year.getStartDate()) || end.isAfter(year.getEndDate())) {
            throw new BusinessException("El periodo debe estar dentro del rango del anio academico");
        }
    }
}
