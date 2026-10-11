package com.quinvoracode.iecmcr.announcement.service.impl;

import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Determina de que salones, grados y cursos recibe anuncios un usuario. El resultado cambia solo cuando
 * cambia una matricula o una asignacion de curso, asi que se guarda en cache y esas operaciones la limpian.
 * Antes se recalculaba en cada feed y en cada dashboard cargando entidades completas.
 */
@Component
@RequiredArgsConstructor
public class AnnouncementAudienceResolver {

    /** Valor centinela para que los IN (...) nunca reciban una lista vacia. */
    private static final List<Long> NO_MATCH = List.of(-1L);

    private final EnrollmentRepository enrollmentRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, key = "#user.id")
    public Audience resolve(AppUserDetails user) {
        List<AnnouncementAudience> audiences = new ArrayList<>();
        audiences.add(AnnouncementAudience.ALL);
        Set<Long> sectionIds = new LinkedHashSet<>();
        Set<Long> gradeIds = new LinkedHashSet<>();
        Set<Long> courseAssignmentIds = new LinkedHashSet<>();

        switch (user.getRoleCode()) {
            case ESTUDIANTE -> {
                audiences.add(AnnouncementAudience.STUDENTS);
                if (user.getStudentId() != null) {
                    enrollmentRepository.findActiveSectionAndGrade(user.getStudentId()).stream()
                            .findFirst()
                            .ifPresent(row -> {
                                Long sectionId = (Long) row[0];
                                sectionIds.add(sectionId);
                                gradeIds.add((Long) row[1]);
                                courseAssignmentIds.addAll(courseAssignmentRepository.findActiveIdsBySectionId(sectionId));
                            });
                }
            }
            case DOCENTE -> {
                audiences.add(AnnouncementAudience.TEACHERS);
                if (user.getTeacherId() != null) {
                    courseAssignmentRepository.findActiveIdsAndSectionsByTeacher(user.getTeacherId()).forEach(row -> {
                        courseAssignmentIds.add((Long) row[0]);
                        sectionIds.add((Long) row[1]);
                    });
                }
            }
            case SECRETARIA, DIRECTOR -> audiences.add(AnnouncementAudience.STAFF);
        }

        return new Audience(
                List.copyOf(audiences),
                orNoMatch(sectionIds),
                orNoMatch(gradeIds),
                orNoMatch(courseAssignmentIds));
    }

    private static List<Long> orNoMatch(Set<Long> ids) {
        return ids.isEmpty() ? NO_MATCH : List.copyOf(ids);
    }

    public record Audience(
            List<AnnouncementAudience> audiences,
            List<Long> sectionIds,
            List<Long> gradeIds,
            List<Long> courseAssignmentIds
    ) {
    }
}
