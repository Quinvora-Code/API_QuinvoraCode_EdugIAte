package com.quinvoracode.iecmcr.announcement.service.impl;

import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementRequest;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementTargetRequest;
import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.announcement.entity.AnnouncementRead;
import com.quinvoracode.iecmcr.announcement.entity.AnnouncementTarget;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementPriority;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementTargetType;
import com.quinvoracode.iecmcr.announcement.mapper.AnnouncementMapper;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementReadRepository;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.enums.FileScope;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final List<Long> NO_MATCH = List.of(-1L);

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementReadRepository announcementReadRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final AnnouncementMapper announcementMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> feed(Pageable pageable) {
        AppUserDetails user = SecurityUtils.currentUser();
        Audience audience = resolveAudience(user);

        var page = announcementRepository.findVisibleFor(
                audience.audiences(), user.getRoleId(), audience.sectionIds(), audience.gradeIds(),
                audience.courseAssignmentIds(), user.getId(), OffsetDateTime.now(), pageable);

        List<Long> ids = page.getContent().stream().map(Announcement::getId).toList();
        Set<Long> read = ids.isEmpty()
                ? Set.of()
                : Set.copyOf(announcementReadRepository.findReadAnnouncementIds(user.getId(), ids));

        return PageResponse.from(page, announcement ->
                announcementMapper.toResponse(announcement, read.contains(announcement.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> latestForCurrentUser(int limit) {
        Pageable pageable = PageRequest.of(0, limit,
                Sort.by(Sort.Direction.DESC, "pinned").and(Sort.by(Sort.Direction.DESC, "publishedAt")));
        return feed(pageable).content();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> manage(AnnouncementStatus status, AnnouncementAudience audience,
                                                     Pageable pageable) {
        return PageResponse.from(announcementRepository.findAllFiltered(status, audience, pageable),
                announcement -> announcementMapper.toResponse(announcement, true));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> mine(AnnouncementStatus status, Pageable pageable) {
        return PageResponse.from(
                announcementRepository.findByAuthor(SecurityUtils.currentUserId(), status, pageable),
                announcement -> announcementMapper.toResponse(announcement, true));
    }

    @Override
    @Transactional(readOnly = true)
    public AnnouncementResponse get(Long announcementId) {
        Announcement announcement = require(announcementId);
        boolean read = announcementReadRepository
                .existsByAnnouncementIdAndUserId(announcementId, SecurityUtils.currentUserId());
        return announcementMapper.toResponse(announcement, read);
    }

    @Override
    @Transactional
    public AnnouncementResponse create(AnnouncementRequest request) {
        AppUserDetails current = SecurityUtils.currentUser();
        User author = userRepository.getReferenceById(current.getId());

        Announcement announcement = Announcement.builder()
                .title(request.title().trim())
                .content(request.content())
                .author(author)
                .audience(resolveAudienceValue(current, request))
                .status(AnnouncementStatus.DRAFT)
                .priority(request.priority() == null ? AnnouncementPriority.NORMAL : request.priority())
                .pinned(request.pinned())
                .expiresAt(request.expiresAt())
                .build();
        applyTargets(announcement, request, current);
        announcementRepository.save(announcement);

        auditService.record("ANNOUNCEMENT_CREATED", "Announcement", announcement.getId(),
                "Se creo el anuncio " + announcement.getTitle());
        return announcementMapper.toResponse(announcement, true);
    }

    @Override
    @Transactional
    public AnnouncementResponse update(Long announcementId, AnnouncementRequest request) {
        Announcement announcement = requireOwned(announcementId);
        AppUserDetails current = SecurityUtils.currentUser();

        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content());
        announcement.setAudience(resolveAudienceValue(current, request));
        announcement.setPriority(request.priority() == null ? AnnouncementPriority.NORMAL : request.priority());
        announcement.setPinned(request.pinned());
        announcement.setExpiresAt(request.expiresAt());
        announcement.getTargets().clear();
        applyTargets(announcement, request, current);

        auditService.record("ANNOUNCEMENT_UPDATED", "Announcement", announcementId,
                "Se actualizo el anuncio " + announcement.getTitle());
        return announcementMapper.toResponse(announcement, true);
    }

    @Override
    @Transactional
    public AnnouncementResponse publish(Long announcementId) {
        Announcement announcement = requireOwned(announcementId);
        announcement.setStatus(AnnouncementStatus.PUBLISHED);
        if (announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(OffsetDateTime.now());
        }
        auditService.record("ANNOUNCEMENT_PUBLISHED", "Announcement", announcementId,
                "Se publico el anuncio " + announcement.getTitle());
        return announcementMapper.toResponse(announcement, true);
    }

    @Override
    @Transactional
    public AnnouncementResponse archive(Long announcementId) {
        Announcement announcement = requireOwned(announcementId);
        announcement.setStatus(AnnouncementStatus.ARCHIVED);
        return announcementMapper.toResponse(announcement, true);
    }

    @Override
    @Transactional
    public AnnouncementResponse uploadImage(Long announcementId, MultipartFile image) {
        Announcement announcement = requireOwned(announcementId);
        FileObject previous = announcement.getImageFile();
        FileObject stored = storageService.storeImage(image, FileScope.ANNOUNCEMENT);
        announcement.setImageFile(stored);
        if (previous != null) {
            storageService.delete(previous.getId());
        }
        return announcementMapper.toResponse(announcement, true);
    }

    @Override
    @Transactional
    public void removeImage(Long announcementId) {
        Announcement announcement = requireOwned(announcementId);
        FileObject image = announcement.getImageFile();
        if (image != null) {
            announcement.setImageFile(null);
            storageService.delete(image.getId());
        }
    }

    @Override
    @Transactional
    public void markAsRead(Long announcementId) {
        Long userId = SecurityUtils.currentUserId();
        if (announcementReadRepository.existsByAnnouncementIdAndUserId(announcementId, userId)) {
            return;
        }
        announcementReadRepository.save(AnnouncementRead.builder()
                .announcement(require(announcementId))
                .user(userRepository.getReferenceById(userId))
                .readAt(OffsetDateTime.now())
                .build());
    }

    @Override
    @Transactional
    public void delete(Long announcementId) {
        Announcement announcement = requireOwned(announcementId);
        FileObject image = announcement.getImageFile();
        announcementRepository.delete(announcement);
        if (image != null) {
            storageService.delete(image.getId());
        }
        auditService.record("ANNOUNCEMENT_DELETED", "Announcement", announcementId,
                "Se elimino el anuncio " + announcement.getTitle());
    }

    private AnnouncementAudience resolveAudienceValue(AppUserDetails current, AnnouncementRequest request) {
        if (current.getRoleCode() == RoleCode.DOCENTE) {
            return AnnouncementAudience.CUSTOM;
        }
        return request.audience();
    }

    private void applyTargets(Announcement announcement, AnnouncementRequest request, AppUserDetails current) {
        List<AnnouncementTargetRequest> targets = request.targets() == null ? List.of() : request.targets();

        if (current.getRoleCode() == RoleCode.DOCENTE) {
            List<Long> ownSections = courseAssignmentRepository
                    .findByTeacherIdAndActiveTrue(current.getTeacherId()).stream()
                    .map(assignment -> assignment.getSection().getId())
                    .distinct()
                    .toList();
            List<Long> ownAssignments = courseAssignmentRepository.findIdsByTeacherId(current.getTeacherId());

            if (targets.isEmpty()) {
                ownSections.forEach(sectionId -> announcement.getTargets().add(AnnouncementTarget.builder()
                        .announcement(announcement)
                        .targetType(AnnouncementTargetType.SECTION)
                        .targetId(sectionId)
                        .build()));
                return;
            }
            for (AnnouncementTargetRequest target : targets) {
                boolean allowed = switch (target.targetType()) {
                    case SECTION -> ownSections.contains(target.targetId());
                    case COURSE_ASSIGNMENT -> ownAssignments.contains(target.targetId());
                    default -> false;
                };
                if (!allowed) {
                    throw new BusinessException(
                            "El docente solo puede dirigir anuncios a sus propios salones y cursos");
                }
                announcement.getTargets().add(AnnouncementTarget.builder()
                        .announcement(announcement)
                        .targetType(target.targetType())
                        .targetId(target.targetId())
                        .build());
            }
            return;
        }

        if (request.audience() == AnnouncementAudience.CUSTOM && targets.isEmpty()) {
            throw new BusinessException("Debe indicar al menos un destinatario para una audiencia personalizada");
        }
        targets.forEach(target -> announcement.getTargets().add(AnnouncementTarget.builder()
                .announcement(announcement)
                .targetType(target.targetType())
                .targetId(target.targetId())
                .build()));
    }

    private Audience resolveAudience(AppUserDetails user) {
        List<AnnouncementAudience> audiences = new ArrayList<>();
        audiences.add(AnnouncementAudience.ALL);
        Collection<Long> sectionIds = new ArrayList<>();
        Collection<Long> gradeIds = new ArrayList<>();
        Collection<Long> courseAssignmentIds = new ArrayList<>();

        switch (user.getRoleCode()) {
            case ESTUDIANTE -> {
                audiences.add(AnnouncementAudience.STUDENTS);
                enrollmentRepository.findActiveEnrollment(user.getStudentId(), EnrollmentStatus.ACTIVE)
                        .ifPresent(enrollment -> {
                            sectionIds.add(enrollment.getSection().getId());
                            gradeIds.add(enrollment.getSection().getGrade().getId());
                            courseAssignmentRepository
                                    .findActiveBySectionId(enrollment.getSection().getId())
                                    .forEach(assignment -> courseAssignmentIds.add(assignment.getId()));
                        });
            }
            case DOCENTE -> {
                audiences.add(AnnouncementAudience.TEACHERS);
                if (user.getTeacherId() != null) {
                    courseAssignmentRepository.findByTeacherIdAndActiveTrue(user.getTeacherId())
                            .forEach(assignment -> {
                                courseAssignmentIds.add(assignment.getId());
                                sectionIds.add(assignment.getSection().getId());
                            });
                }
            }
            case SECRETARIA, DIRECTOR -> audiences.add(AnnouncementAudience.STAFF);
        }

        return new Audience(
                audiences,
                sectionIds.isEmpty() ? NO_MATCH : sectionIds,
                gradeIds.isEmpty() ? NO_MATCH : gradeIds,
                courseAssignmentIds.isEmpty() ? NO_MATCH : courseAssignmentIds);
    }

    private Announcement require(Long announcementId) {
        return announcementRepository.findDetailedById(announcementId)
                .orElseThrow(() -> ResourceNotFoundException.of("Anuncio", announcementId));
    }

    private Announcement requireOwned(Long announcementId) {
        Announcement announcement = require(announcementId);
        AppUserDetails current = SecurityUtils.currentUser();
        if (current.getRoleCode() == RoleCode.DIRECTOR
                || announcement.getAuthor().getId().equals(current.getId())) {
            return announcement;
        }
        throw new AccessDeniedOperationException("El anuncio pertenece a otro usuario");
    }

    private record Audience(
            Collection<AnnouncementAudience> audiences,
            Collection<Long> sectionIds,
            Collection<Long> gradeIds,
            Collection<Long> courseAssignmentIds
    ) {
    }
}
