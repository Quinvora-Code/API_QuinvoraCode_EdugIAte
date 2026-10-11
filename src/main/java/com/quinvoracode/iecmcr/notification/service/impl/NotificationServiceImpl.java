package com.quinvoracode.iecmcr.notification.service.impl;

import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.notification.dto.NotificationResponse;
import com.quinvoracode.iecmcr.notification.dto.NotificationSummaryResponse;
import com.quinvoracode.iecmcr.notification.entity.Notification;
import com.quinvoracode.iecmcr.notification.enums.NotificationType;
import com.quinvoracode.iecmcr.notification.mapper.NotificationMapper;
import com.quinvoracode.iecmcr.notification.repository.NotificationRepository;
import com.quinvoracode.iecmcr.notification.service.NotificationService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public void push(Long userId, NotificationType type, String title, String message,
                     String referenceType, Long referenceId) {
        notificationRepository.save(build(userId, type, title, message, referenceType, referenceId));
    }

    @Override
    @Transactional
    public void pushToSectionStudents(Long sectionId, NotificationType type, String title, String message,
                                      String referenceType, Long referenceId) {
        notificationRepository.pushToActiveStudentsOfSection(sectionId, type.name(),
                truncate(title, 160), truncate(message, 500), referenceType, referenceId);
    }

    @Override
    @Transactional
    public void pushToAll(Collection<Long> userIds, NotificationType type, String title, String message,
                          String referenceType, Long referenceId) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        List<Notification> notifications = userIds.stream()
                .distinct()
                .map(userId -> build(userId, type, title, message, referenceType, referenceId))
                .toList();
        notificationRepository.saveAll(notifications);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, Pageable pageable) {
        return PageResponse.from(
                notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable),
                notificationMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> latest(Long userId) {
        return notificationRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSummaryResponse summary(Long userId) {
        return new NotificationSummaryResponse(unreadCount(userId), latest(userId));
    }

    @Override
    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Notificacion", notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedOperationException("La notificacion no pertenece al usuario autenticado");
        }
        if (notification.getReadAt() == null) {
            notification.setReadAt(OffsetDateTime.now());
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId, OffsetDateTime.now());
    }

    private Notification build(Long userId, NotificationType type, String title, String message,
                               String referenceType, Long referenceId) {
        return Notification.builder()
                .user(userRepository.getReferenceById(userId))
                .type(type)
                .title(title)
                .message(message)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    private static String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
