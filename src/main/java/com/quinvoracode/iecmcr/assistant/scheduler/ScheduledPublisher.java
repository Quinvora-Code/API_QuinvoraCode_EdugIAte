package com.quinvoracode.iecmcr.assistant.scheduler;

import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assistant.config.AssistantProperties;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionStatus;
import com.quinvoracode.iecmcr.assistant.repository.AssistantActionRepository;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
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

    @Scheduled(fixedDelayString = "${app.assistant.scheduler-delay-ms:60000}")
    @Transactional
    public void publicarProgramados() {
        OffsetDateTime ahora = OffsetDateTime.now();

        List<Announcement> anuncios = announcementRepository
                .findByStatusAndScheduledAtLessThanEqual(AnnouncementStatus.DRAFT, ahora);
        for (Announcement anuncio : anuncios) {
            ejecutarComo(anuncio.getAuthor().getId(), () -> announcementService.publish(anuncio.getId()),
                    "anuncio " + anuncio.getId());
            anuncio.setScheduledAt(null);
        }

        List<Assignment> trabajos = assignmentRepository
                .findByStatusAndScheduledAtLessThanEqual(AssignmentStatus.DRAFT, ahora);
        for (Assignment trabajo : trabajos) {
            Long autorId = trabajo.getCreatedBy();
            if (autorId == null) {
                log.warn("El trabajo {} no tiene autor registrado y no se pudo publicar solo", trabajo.getId());
                continue;
            }
            ejecutarComo(autorId, () -> assignmentService.publish(trabajo.getId()), "trabajo " + trabajo.getId());
            trabajo.setScheduledAt(null);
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

    private void ejecutarComo(Long userId, Runnable accion, String descripcion) {
        SecurityContext anterior = SecurityContextHolder.getContext();
        try {
            AppUserDetails principal = userPrincipalService.loadById(userId);
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities()));
            SecurityContextHolder.setContext(contexto);
            accion.run();
            log.info("Se publico automaticamente el {}", descripcion);
        } catch (RuntimeException e) {
            log.warn("No se pudo publicar automaticamente el {}: {}", descripcion, e.getMessage());
        } finally {
            SecurityContextHolder.setContext(anterior);
        }
    }

}
