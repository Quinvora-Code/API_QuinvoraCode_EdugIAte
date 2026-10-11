package com.quinvoracode.iecmcr.notification.dto;

import java.util.List;

/** Lo que necesita la campana del portal: contador de no leidas y ultimas notificaciones. */
public record NotificationSummaryResponse(
        long unreadCount,
        List<NotificationResponse> latest
) {
}
