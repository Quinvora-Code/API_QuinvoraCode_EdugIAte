package com.quinvoracode.iecmcr.notification.controller;

import com.quinvoracode.iecmcr.notification.dto.NotificationResponse;
import com.quinvoracode.iecmcr.notification.dto.NotificationSummaryResponse;
import com.quinvoracode.iecmcr.notification.service.NotificationService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.CurrentUser;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Notificaciones")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "Lista paginada de notificaciones del usuario autenticado")
    @GetMapping
    public ResponseEntity<PageResponse<NotificationResponse>> list(@CurrentUser AppUserDetails user,
                                                                   @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationService.list(user.getId(), pageable));
    }

    @Operation(summary = "Ultimas notificaciones para la campana del portal")
    @GetMapping("/latest")
    public ResponseEntity<List<NotificationResponse>> latest(@CurrentUser AppUserDetails user) {
        return ResponseEntity.ok(notificationService.latest(user.getId()));
    }

    @Operation(summary = "Contador de no leidas y ultimas notificaciones en una sola consulta")
    @GetMapping("/summary")
    public ResponseEntity<NotificationSummaryResponse> summary(@CurrentUser AppUserDetails user) {
        return ResponseEntity.ok(notificationService.summary(user.getId()));
    }

    @Operation(summary = "Cantidad de notificaciones sin leer")
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@CurrentUser AppUserDetails user) {
        return ResponseEntity.ok(Map.of("count", notificationService.unreadCount(user.getId())));
    }

    @Operation(summary = "Marca una notificacion como leida")
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<MessageResponse> markAsRead(@CurrentUser AppUserDetails user,
                                                      @PathVariable Long notificationId) {
        notificationService.markAsRead(user.getId(), notificationId);
        return ResponseEntity.ok(MessageResponse.of("Notificacion marcada como leida"));
    }

    @Operation(summary = "Marca todas las notificaciones como leidas")
    @PatchMapping("/read-all")
    public ResponseEntity<MessageResponse> markAllAsRead(@CurrentUser AppUserDetails user) {
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.ok(MessageResponse.of("Notificaciones marcadas como leidas"));
    }
}
