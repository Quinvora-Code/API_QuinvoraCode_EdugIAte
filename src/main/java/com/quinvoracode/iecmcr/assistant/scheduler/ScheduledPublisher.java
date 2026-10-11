package com.quinvoracode.iecmcr.assistant.scheduler;

import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assistant.config.AssistantProperties;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionStatus;
import com.quinvoracode.iecmcr.assistant.repository.AssistantActionRepository;
import com.quinvoracode.iecmcr.notification.enums.NotificationType;
import com.quinvoracode.iecmcr.notification.service.NotificationService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.shared.tx.Transactions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Publica a su hora los anuncios y trabajos programados. Actua en nombre de quien los programo,
 * para que las validaciones, notificaciones y la auditoria queden igual que si los publicara esa persona.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledPublisher {

    private final AnnouncementRepository announcementRepository;
    private final AssignmentRepository assignmentRepository;
    private final AnnouncementService announcementService;
    private final AssignmentService assignmentService;
    private final AssistantActionRepository actionRepository;
    private final AssistantProperties properties;
    private final UserPrincipalService userPrincipalService;
    private final NotificationService notificationService;
    private final Transactions transactions;

    /**
     * Cada publicacion corre en su propia transaccion. Antes todas compartian una sola: si una fallaba
     * (por ejemplo, un cuestionario sin preguntas) la transaccion quedaba marcada para rollback, no se
     * publicaba ninguna y el ciclo se repetia cada minuto sin fin. Ahora la que falla se deja en borrador,
     * se quita su programacion y se avisa a su autor.
     */
    @Scheduled(fixedDelayString = "${app.assistant.scheduler-delay-ms:60000}")
    public void publicarProgramados() {
        OffsetDateTime ahora = OffsetDateTime.now();
        List<Programado> anuncios = transactions.read(() -> announcementRepository
                .findByStatusAndScheduledAtLessThanEqual(AnnouncementStatus.DRAFT, ahora).stream()
                .map(anuncio -> new Programado(anuncio.getId(), anuncio.getAuthor().getId(), anuncio.getTitle()))
                .toList());
        for (Programado anuncio : anuncios) {
            publicar(anuncio, "anuncio",
                    () -> announcementService.publish(anuncio.id()),
                    () -> announcementRepository.findById(anuncio.id()).ifPresent(item -> item.setScheduledAt(null)),
                    NotificationType.ANNOUNCEMENT, "Announcement");
        }

        List<Programado> trabajos = transactions.read(() -> assignmentRepository
                .findByStatusAndScheduledAtLessThanEqual(AssignmentStatus.DRAFT, ahora).stream()
                .map(trabajo -> new Programado(trabajo.getId(), trabajo.getCreatedBy(), trabajo.getTitle()))
                .toList());
        for (Programado trabajo : trabajos) {
            if (trabajo.autorId() == null) {
                log.warn("El trabajo {} no tiene autor registrado y no se pudo publicar solo", trabajo.id());
                transactions.write(() -> assignmentRepository.findById(trabajo.id())
                        .ifPresent(item -> item.setScheduledAt(null)));
                continue;
            }
            publicar(trabajo, "trabajo",
                    () -> assignmentService.publish(trabajo.id()),
                    () -> assignmentRepository.findById(trabajo.id()).ifPresent(item -> item.setScheduledAt(null)),
                    NotificationType.ASSIGNMENT_PUBLISHED, "Assignment");
        }
    }

    /** Las propuestas del asistente que nadie confirmo caducan solas. */
    @Scheduled(cron = "${app.assistant.expire-cron:0 10 * * * *}")
    @Transactional
    public void expirarPropuestas() {
        OffsetDateTime limite = OffsetDateTime.now().minusHours(properties.actionTtlHours());
        int expiradas = actionRepository.expirePending(limite, OffsetDateTime.now());
        if (expiradas > 0) {
            log.info("{} propuestas del asistente caducaron sin confirmacion", expiradas);
        }
    }

    private void publicar(Programado item, String tipo, Runnable publicacion, Runnable quitarProgramacion,
                          NotificationType tipoAviso, String referencia) {
        try {
            ejecutarComo(item.autorId(), () -> transactions.write(() -> {
                publicacion.run();
                quitarProgramacion.run();
            }));
            log.info("Se publico automaticamente el {} {}", tipo, item.id());
        } catch (RuntimeException e) {
            log.warn("No se pudo publicar automaticamente el {} {}: {}", tipo, item.id(), e.getMessage());
            try {
                transactions.write(() -> {
                    quitarProgramacion.run();
                    notificationService.push(item.autorId(), tipoAviso,
                            recortar("No se pudo publicar a la hora programada: " + item.titulo(), 160),
                            recortar("Quedo en borrador. Motivo: " + e.getMessage(), 500),
                            referencia, item.id());
                });
            } catch (RuntimeException aviso) {
                log.warn("No se pudo registrar el fallo de publicacion del {} {}: {}", tipo, item.id(), aviso.getMessage());
            }
        }
    }

    private void ejecutarComo(Long userId, Runnable accion) {
        SecurityContext anterior = SecurityContextHolder.getContext();
        try {
            AppUserDetails principal = userPrincipalService.loadById(userId);
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities()));
            SecurityContextHolder.setContext(contexto);
            accion.run();
        } finally {
            SecurityContextHolder.setContext(anterior);
        }
    }

    private static String recortar(String valor, int maximo) {
        if (valor == null) {
            return null;
        }
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }

    private record Programado(Long id, Long autorId, String titulo) {
    }
}
