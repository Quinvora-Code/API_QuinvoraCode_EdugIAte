package com.quinvoracode.iecmcr.assistant.service.impl;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementRequest;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementPriority;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentRequest;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assistant.dto.AnnouncementProposal;
import com.quinvoracode.iecmcr.assistant.dto.AssignmentProposal;
import com.quinvoracode.iecmcr.assistant.entity.AssistantAction;
import com.quinvoracode.iecmcr.assistant.util.Fechas;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Ejecuta una accion ya confirmada por la persona, usando los mismos servicios del portal:
 * los permisos y las validaciones de siempre se aplican igual.
 */
@Service
@RequiredArgsConstructor
public class AssistantActionExecutor {

    private final AnnouncementService announcementService;
    private final AssignmentService assignmentService;
    private final AnnouncementRepository announcementRepository;
    private final AssignmentRepository assignmentRepository;
    private final Fechas fechas;
    private final ObjectMapper objectMapper;

    @Transactional
    public Long execute(AssistantAction accion) {
        return switch (accion.getType()) {
            case ANNOUNCEMENT -> crearAnuncio(leer(accion, AnnouncementProposal.class));
            case ASSIGNMENT -> crearTrabajo(leer(accion, AssignmentProposal.class));
        };
    }

    private Long crearAnuncio(AnnouncementProposal propuesta) {
        AnnouncementRequest request = new AnnouncementRequest(
                propuesta.titulo(),
                propuesta.contenido(),
                audiencia(propuesta.audiencia()),
                prioridad(propuesta.prioridad()),
                propuesta.fijado(),
                fechas.parsear(propuesta.expiraEl()),
                null);

        AnnouncementResponse creado = announcementService.create(request);
        OffsetDateTime programado = fechas.futuro(propuesta.programarPara());

        if (programado != null) {
            Announcement anuncio = announcementRepository.findById(creado.id())
                    .orElseThrow(() -> new BusinessException("No encontre el anuncio recien creado"));
            anuncio.setScheduledAt(programado);
        } else if (propuesta.publicarAhora()) {
            announcementService.publish(creado.id());
        }
        return creado.id();
    }

    private Long crearTrabajo(AssignmentProposal propuesta) {
        if (propuesta.cursoAsignacionId() == null) {
            throw new BusinessException("Falta indicar el curso y salon del trabajo");
        }
        OffsetDateTime entrega = fechas.parsear(propuesta.fechaEntrega());
        if (entrega == null) {
            throw new BusinessException("Falta la fecha de entrega del trabajo");
        }
        OffsetDateTime inicio = fechas.parsear(propuesta.fechaInicio());

        AssignmentRequest request = new AssignmentRequest(
                propuesta.cursoAsignacionId(),
                null,
                propuesta.titulo(),
                propuesta.descripcion(),
                tipo(propuesta.tipo()),
                propuesta.puntajeMaximo() == null ? BigDecimal.valueOf(20) : propuesta.puntajeMaximo(),
                inicio == null ? OffsetDateTime.now() : inicio,
                entrega,
                propuesta.permitirTarde(),
                BigDecimal.ZERO,
                null);

        AssignmentResponse creado = assignmentService.create(request);
        OffsetDateTime programado = fechas.futuro(propuesta.programarPara());

        if (programado != null) {
            Assignment trabajo = assignmentRepository.findById(creado.id())
                    .orElseThrow(() -> new BusinessException("No encontre el trabajo recien creado"));
            trabajo.setScheduledAt(programado);
        }
        return creado.id();
    }

    private AnnouncementAudience audiencia(String valor) {
        try {
            return valor == null ? AnnouncementAudience.ALL : AnnouncementAudience.valueOf(valor);
        } catch (IllegalArgumentException e) {
            return AnnouncementAudience.ALL;
        }
    }

    private AnnouncementPriority prioridad(String valor) {
        try {
            return valor == null ? AnnouncementPriority.NORMAL : AnnouncementPriority.valueOf(valor);
        } catch (IllegalArgumentException e) {
            return AnnouncementPriority.NORMAL;
        }
    }

    private AssignmentType tipo(String valor) {
        try {
            return valor == null ? AssignmentType.FILE_UPLOAD : AssignmentType.valueOf(valor);
        } catch (IllegalArgumentException e) {
            return AssignmentType.FILE_UPLOAD;
        }
    }

    private <T> T leer(AssistantAction accion, Class<T> tipo) {
        try {
            return objectMapper.readValue(accion.getPayload(), tipo);
        } catch (JacksonException e) {
            throw new BusinessException("La propuesta guardada no se pudo leer");
        }
    }
}
