package com.quinvoracode.iecmcr.notification.service;

import com.quinvoracode.iecmcr.notification.dto.NotificationResponse;
import com.quinvoracode.iecmcr.notification.dto.NotificationSummaryResponse;
import com.quinvoracode.iecmcr.notification.enums.NotificationType;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;

public interface NotificationService {

    void push(Long userId, NotificationType type, String title, String message, String referenceType, Long referenceId);

    /** Notifica a los alumnos con matricula activa en el salon, en una sola sentencia. */
    void pushToSectionStudents(Long sectionId, NotificationType type, String title, String message,
                               String referenceType, Long referenceId);

    void pushToAll(Collection<Long> userIds, NotificationType type, String title, String message,
                   String referenceType, Long referenceId);

    PageResponse<NotificationResponse> list(Long userId, Pageable pageable);

    List<NotificationResponse> latest(Long userId);

    long unreadCount(Long userId);

    NotificationSummaryResponse summary(Long userId);

    void markAsRead(Long userId, Long notificationId);

    void markAllAsRead(Long userId);
}
