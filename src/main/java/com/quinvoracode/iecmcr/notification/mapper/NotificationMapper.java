package com.quinvoracode.iecmcr.notification.mapper;

import com.quinvoracode.iecmcr.notification.dto.NotificationResponse;
import com.quinvoracode.iecmcr.notification.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReferenceType(),
                notification.getReferenceId(),
                notification.getReadAt() != null,
                notification.getCreatedAt());
    }
}
