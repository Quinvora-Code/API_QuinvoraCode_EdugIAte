package com.quinvoracode.iecmcr.enrollment.service.impl;

import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.mapper.AcademicMapper;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.academic.service.AcademicYearService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.dashboard.repository.DashboardStatsRepository;
import com.quinvoracode.iecmcr.dashboard.service.support.PerformanceCalculator;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionCandidateResponse;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionPreviewResponse;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionRequest;
import com.quinvoracode.iecmcr.enrollment.dto.PromotionResultResponse;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.entity.PromotionBatch;
import com.quinvoracode.iecmcr.enrollment.entity.PromotionBatchItem;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.enums.FinalResult;
import com.quinvoracode.iecmcr.enrollment.enums.PromotionAction;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.enrollment.repository.PromotionBatchItemRepository;
import com.quinvoracode.iecmcr.enrollment.repository.PromotionBatchRepository;
import com.quinvoracode.iecmcr.enrollment.service.PromotionService;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Set;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

    private final EnrollmentRepository enrollmentRepository;
    private final SectionRepository sectionRepository;
    private final PromotionBatchRepository promotionBatchRepository;
    private final PromotionBatchItemRepository promotionBatchItemRepository;
    private final DashboardStatsRepository statsRepository;
    private final PerformanceCalculator calculator;
    private final UserRepository userRepository;
    private final AcademicYearService academicYearService;
    private final AcademicMapper academicMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public PromotionPreviewResponse preview(Long sourceSectionId, Long targetAcademicYearId) {
        Section source = requireSection(sourceSectionId);

        // Mismo calculo que Reportes y Dashboards: asistencia del salon y promedio normalizado a 20 del anio.
        // Antes se usaba la media cruda de todas las notas del alumno, sin normalizar ni filtrar por anio.
        Map<Long, StudentPerformanceResponse> performance = calculator
                .evaluateAll(statsRepository.studentPerformance(List.of(sourceSectionId))).stream()
                .collect(Collectors.toMap(StudentPerformanceResponse::studentId, Function.identity(), (a, b) -> a));

        List<PromotionCandidateResponse> candidates = enrollmentRepository
                .findBySectionAndStatus(sourceSectionId, EnrollmentStatus.ACTIVE).stream()
                .map(enrollment -> {
                    StudentPerformanceResponse row = performance.get(enrollment.getStudent().getId());
                    return new PromotionCandidateResponse(
                            enrollment.getStudent().getId(),
                            enrollment.getStudent().getStudentCode(),
                            enrollment.getStudent().getPerson().getListingName(),
                            enrollment.getId(),
                            row == null ? null : row.attendanceRate(),
                            row == null ? null : row.averageScore());
                })
                .toList();

        int nextOrdinal = source.getGrade().getOrdinal() + 1;
        List<Section> suggested = sectionRepository.findByAcademicYear(targetAcademicYearId, true).stream()
                .filter(section -> section.getGrade().getOrdinal() == nextOrdinal)
                .toList();

        return new PromotionPreviewResponse(
                academicMapper.toResponse(source, candidates.size()),
                suggested.stream()
                        .map(section -> academicMapper.toResponse(section, countEnrolled(section.getId())))
                        .toList(),
                candidates);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, allEntries = true)
    public PromotionResultResponse promote(PromotionRequest request) {
        Section source = requireSection(request.sourceSectionId());
        Section target = requireSection(request.targetSectionId());
        assertPromotionTarget(source, target);

        List<Enrollment> activeEnrollments = enrollmentRepository
                .findBySectionAndStatus(source.getId(), EnrollmentStatus.ACTIVE);
        if (activeEnrollments.isEmpty()) {
            throw new BusinessException("El salon de origen no tiene alumnos matriculados");
        }

        Set<Long> retainedIds = new LinkedHashSet<>(
                request.retainedStudentIds() == null ? List.of() : request.retainedStudentIds());
        Set<Long> promotedIds = new LinkedHashSet<>(
                request.promotedStudentIds() == null || request.promotedStudentIds().isEmpty()
                        ? activeEnrollments.stream().map(e -> e.getStudent().getId()).toList()
                        : request.promotedStudentIds());
        promotedIds.removeAll(retainedIds);

        Section retainedSection = resolveRetainedSection(request, source, target, retainedIds);
        assertCapacityAvailable(target, promotedIds.size());
        if (retainedSection != null && !retainedSection.getId().equals(target.getId())) {
            assertCapacityAvailable(retainedSection, retainedIds.size());
        }

        PromotionBatch batch = promotionBatchRepository.save(PromotionBatch.builder()
                .sourceAcademicYear(source.getAcademicYear())
                .targetAcademicYear(target.getAcademicYear())
                .sourceSection(source)
                .targetSection(target)
                .promotedCount(0)
                .retainedCount(0)
                .notes(request.notes())
                .executedBy(userRepository.getReferenceById(SecurityUtils.currentUserId()))
                .executedAt(OffsetDateTime.now())
                .build());

        List<String> warnings = new ArrayList<>();
        int promoted = 0;
        int retained = 0;

        for (Enrollment enrollment : activeEnrollments) {
            Long studentId = enrollment.getStudent().getId();
            boolean isRetained = retainedIds.contains(studentId);
            if (!isRetained && !promotedIds.contains(studentId)) {
                registerItem(batch, enrollment, PromotionAction.SKIPPED, null);
                continue;
            }

            Section destination = isRetained ? retainedSection : target;
            if (enrollmentRepository.existsByStudentIdAndAcademicYearId(
                    studentId, destination.getAcademicYear().getId())) {
                warnings.add("%s ya tenia matricula en %d".formatted(
                        enrollment.getStudent().getPerson().getListingName(),
                        destination.getAcademicYear().getYear()));
                registerItem(batch, enrollment, PromotionAction.SKIPPED, null);
                continue;
            }

            enrollment.setFinalResult(isRetained ? FinalResult.RETAINED : FinalResult.PROMOTED);
            if (source.getAcademicYear().getStatus() == AcademicYearStatus.CLOSED) {
                enrollment.setStatus(EnrollmentStatus.CLOSED);
            }

            enrollmentRepository.save(Enrollment.builder()
                    .student(enrollment.getStudent())
                    .section(destination)
                    .academicYear(destination.getAcademicYear())
                    .enrollmentDate(LocalDate.now())
                    .status(EnrollmentStatus.ACTIVE)
                    .build());

            registerItem(batch, enrollment, isRetained ? PromotionAction.RETAINED : PromotionAction.PROMOTED, destination);
            if (isRetained) {
                retained++;
            } else {
                promoted++;
            }
        }

        batch.setPromotedCount(promoted);
        batch.setRetainedCount(retained);

        auditService.record("SECTION_PROMOTED", "PromotionBatch", batch.getId(),
                "Promocion de %s a %s: %d promovidos, %d repitentes".formatted(
                        source.getDisplayName(), target.getDisplayName(), promoted, retained));

        return new PromotionResultResponse(
                batch.getId(),
                source.getDisplayName(),
                target.getDisplayName(),
                promoted,
                retained,
                batch.getExecutedAt(),
                warnings);
    }

    private void registerItem(PromotionBatch batch, Enrollment enrollment, PromotionAction action, Section destination) {
        promotionBatchItemRepository.save(PromotionBatchItem.builder()
                .promotionBatch(batch)
                .student(enrollment.getStudent())
                .action(action)
                .resultingSection(destination)
                .createdAt(OffsetDateTime.now())
                .build());
    }

    private Section resolveRetainedSection(PromotionRequest request, Section source, Section target, Set<Long> retainedIds) {
        if (retainedIds.isEmpty()) {
            return null;
        }
        if (request.retainedSectionId() != null) {
            Section retained = requireSection(request.retainedSectionId());
            if (!retained.getAcademicYear().getId().equals(target.getAcademicYear().getId())) {
                throw new BusinessException("El salon de repitentes debe pertenecer al anio academico destino");
            }
            return retained;
        }
        return sectionRepository.findByAcademicYear(target.getAcademicYear().getId(), true).stream()
                .filter(section -> section.getGrade().getId().equals(source.getGrade().getId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "Debe indicar el salon destino para los alumnos que repiten el grado"));
    }

    private void assertPromotionTarget(Section source, Section target) {
        if (source.getId().equals(target.getId())) {
            throw new BusinessException("El salon destino debe ser distinto al de origen");
        }
        if (target.getAcademicYear().getYear() <= source.getAcademicYear().getYear()) {
            throw new BusinessException("El anio academico destino debe ser posterior al de origen");
        }
        if (target.getAcademicYear().getStatus() == AcademicYearStatus.CLOSED) {
            throw new BusinessException("El anio academico destino esta cerrado");
        }
        if (!target.isActive()) {
            throw new BusinessException("El salon destino esta inactivo");
        }
    }

    private void assertCapacityAvailable(Section section, int incoming) {
        long enrolled = countEnrolled(section.getId());
        if (enrolled + incoming > section.getCapacity()) {
            throw new BusinessException("El salon %s solo admite %d alumnos y se intentan matricular %d".formatted(
                    section.getDisplayName(), section.getCapacity(), enrolled + incoming));
        }
    }

    private long countEnrolled(Long sectionId) {
        return enrollmentRepository.countBySectionIdAndStatus(sectionId, EnrollmentStatus.ACTIVE);
    }

    private Section requireSection(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Salon", sectionId));
    }
}
