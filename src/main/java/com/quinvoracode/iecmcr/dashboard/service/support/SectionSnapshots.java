package com.quinvoracode.iecmcr.dashboard.service.support;

import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.mapper.AssignmentMapper;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.dashboard.dto.StudentPerformanceResponse;
import com.quinvoracode.iecmcr.dashboard.repository.DashboardStatsRepository;
import com.quinvoracode.iecmcr.dashboard.repository.projection.StudentPerformanceView;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.mapper.ScheduleMapper;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Vistas por salon que comparten todos sus alumnos. Un salon de 35 alumnos que entra al dashboard al mismo
 * tiempo calculaba 35 veces el mismo rendimiento consolidado; ahora se calcula una vez y se reutiliza
 * durante unos segundos (ver tiempos en {@link CacheConfig}).
 */
@Component
@RequiredArgsConstructor
public class SectionSnapshots {

    private static final int UPCOMING_DAYS = 7;

    private final DashboardStatsRepository statsRepository;
    private final PerformanceCalculator calculator;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final ScheduleMapper scheduleMapper;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentMapper assignmentMapper;
    private final CacheManager cacheManager;

    /**
     * Rendimiento de los alumnos de varios salones, en el orden de los ids recibidos. Los salones que no
     * estan en cache se calculan juntos en una sola consulta.
     */
    @Transactional(readOnly = true)
    public List<StudentPerformanceResponse> performance(List<Long> sectionIds) {
        List<Long> ids = sectionIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Cache cache = Objects.requireNonNull(cacheManager.getCache(CacheConfig.SECTION_PERFORMANCE));
        Map<Long, List<StudentPerformanceResponse>> bySection = new HashMap<>();
        List<Long> missing = new ArrayList<>();
        for (Long id : ids) {
            @SuppressWarnings("unchecked")
            List<StudentPerformanceResponse> cached = cache.get(id, List.class);
            if (cached == null) {
                missing.add(id);
            } else {
                bySection.put(id, cached);
            }
        }
        if (!missing.isEmpty()) {
            Map<Long, List<StudentPerformanceResponse>> loaded = statsRepository.studentPerformance(missing).stream()
                    .collect(Collectors.groupingBy(StudentPerformanceView::getSectionId,
                            Collectors.mapping(calculator::evaluate, Collectors.toList())));
            for (Long id : missing) {
                List<StudentPerformanceResponse> rows = List.copyOf(loaded.getOrDefault(id, List.of()));
                cache.put(id, rows);
                bySection.put(id, rows);
            }
        }
        return ids.stream().flatMap(id -> bySection.get(id).stream()).toList();
    }

    /** Bloques activos del horario semanal del salon. Se invalida al cambiar horarios o cursos. */
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.SECTION_SCHEDULE, key = "#sectionId")
    public List<ScheduleSlotResponse> scheduleOf(Long sectionId) {
        return scheduleSlotRepository.findBySection(sectionId).stream()
                .map(scheduleMapper::toResponse)
                .toList();
    }

    /** Trabajos publicados del salon que vencen en los proximos dias. */
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.SECTION_UPCOMING, key = "#sectionId")
    public List<AssignmentResponse> upcomingOf(Long sectionId) {
        OffsetDateTime now = OffsetDateTime.now();
        return assignmentRepository.findUpcomingForSection(sectionId, now, now.plusDays(UPCOMING_DAYS)).stream()
                .map(assignment -> assignmentMapper.toResponse(assignment, List.of(), false, null))
                .toList();
    }
}
