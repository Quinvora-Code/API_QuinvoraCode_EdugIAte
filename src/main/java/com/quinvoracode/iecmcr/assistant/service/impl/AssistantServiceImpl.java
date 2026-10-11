package com.quinvoracode.iecmcr.assistant.service.impl;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.quinvoracode.iecmcr.assistant.config.AssistantProperties;
import com.quinvoracode.iecmcr.assistant.data.DataAccessScope;
import com.quinvoracode.iecmcr.assistant.data.DataQueryService;
import com.quinvoracode.iecmcr.assistant.data.ReadOnlyQueryGuard.QueryNotAllowedException;
import com.quinvoracode.iecmcr.assistant.dto.AnnouncementProposal;
import com.quinvoracode.iecmcr.assistant.dto.AssignmentProposal;
import com.quinvoracode.iecmcr.assistant.dto.AssistantActionResponse;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.ChatMessage;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.FormField;
import com.quinvoracode.iecmcr.assistant.dto.AssistantStatusResponse;
import com.quinvoracode.iecmcr.assistant.entity.AssistantAction;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionStatus;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionType;
import com.quinvoracode.iecmcr.assistant.exception.AssistantUnavailableException;
import com.quinvoracode.iecmcr.assistant.gemini.GeminiClient;
import com.quinvoracode.iecmcr.assistant.gemini.GeminiClient.FunctionCall;
import com.quinvoracode.iecmcr.assistant.gemini.GeminiClient.GeminiRequest;
import com.quinvoracode.iecmcr.assistant.gemini.GeminiClient.GeminiTurn;
import com.quinvoracode.iecmcr.assistant.prompt.PromptBuilder;
import com.quinvoracode.iecmcr.assistant.repository.AssistantActionRepository;
import com.quinvoracode.iecmcr.assistant.service.AssistantCapabilities;
import com.quinvoracode.iecmcr.assistant.service.AssistantEventSink;
import com.quinvoracode.iecmcr.assistant.service.AssistantService;
import com.quinvoracode.iecmcr.assistant.service.support.AssistantThrottle;
import com.quinvoracode.iecmcr.assistant.tools.ToolCatalog;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Coordina la conversacion con el modelo: arma el contexto, transmite la respuesta y ejecuta
 * las herramientas que el rol permite. Las acciones que modifican datos quedan pendientes
 * de confirmacion de una persona.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssistantServiceImpl implements AssistantService {

    private static final int FILAS_PARA_EL_MODELO = 60;
    private static final int FILAS_PARA_LA_VISTA = 20;

    private final AssistantProperties properties;
    private final GeminiClient gemini;
    private final PromptBuilder promptBuilder;
    private final ToolCatalog toolCatalog;
    private final DataQueryService dataQueryService;
    private final AssistantActionRepository actionRepository;
    private final AssistantActionExecutor actionExecutor;
    private final AssistantCoursesReader coursesReader;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AssistantThrottle throttle;

    @Override
    public void chat(AssistantChatRequest request, AssistantEventSink sink) {
        AppUserDetails user = SecurityUtils.currentUser();
        AssistantCapabilities capabilities = AssistantCapabilities.of(user);
        if (!capabilities.chat()) {
            throw new AccessDeniedOperationException("El asistente no esta habilitado para tu rol");
        }
        if (!properties.configured()) {
            sink.emit("error", "El asistente aun no esta configurado. Avisa a soporte: falta la clave del servicio de IA.");
            return;
        }
        if (!throttle.allowMessage(user.getId())) {
            sink.emit("error", "Estas enviando mensajes muy seguido. Espera un momento y vuelve a intentarlo.");
            return;
        }
        if (!throttle.tryAcquire()) {
            sink.emit("error", "El asistente esta atendiendo muchas consultas. Intenta de nuevo en unos segundos.");
            return;
        }
        try {
            conversar(request, sink, user, capabilities);
        } finally {
            throttle.release();
        }
    }

    private void conversar(AssistantChatRequest request, AssistantEventSink sink, AppUserDetails user,
                           AssistantCapabilities capabilities) {

        List<JsonNode> contents = contenidos(request);
        String system = promptBuilder.build(user, capabilities, request.contextoSeguro());
        List<JsonNode> tools = toolCatalog.declarations(capabilities, request.contextoSeguro());
        String model = properties.model(request.profundo());

        long inicio = System.currentTimeMillis();
        long[] primerToken = {0};
        Set<String> herramientas = new LinkedHashSet<>();
        String error = null;

        try {
            for (int ronda = 0; ronda < properties.maxToolRounds(); ronda++) {
                GeminiTurn turno = gemini.stream(
                        new GeminiRequest(model, system, contents, tools,
                                properties.thinkingLevel(request.profundo()), properties.maxOutputTokens()),
                        texto -> {
                            if (primerToken[0] == 0) {
                                primerToken[0] = System.currentTimeMillis() - inicio;
                            }
                            sink.emit("texto", texto);
                        });

                if (!turno.hasCalls()) {
                    break;
                }
                contents.add(contenido("model", turno.modelParts()));

                List<JsonNode> respuestas = new ArrayList<>();
                for (FunctionCall llamada : turno.calls()) {
                    herramientas.add(llamada.name());
                    Map<String, Object> resultado = ejecutar(llamada, user, capabilities, request, sink);
                    respuestas.add(functionResponse(llamada.name(), resultado));
                }
                contents.add(contenido("user", respuestas));
            }
            sink.emit("fin", Map.of(
                    "modelo", model,
                    "ms", System.currentTimeMillis() - inicio,
                    "primerTokenMs", primerToken[0]));

        } catch (AssistantUnavailableException e) {
            error = e.getMessage();
            sink.emit("error", e.getMessage());
        } catch (RuntimeException e) {
            log.error("Fallo inesperado del asistente", e);
            error = "interno";
            sink.emit("error", "Ocurrio un error inesperado. Intenta de nuevo.");
        } finally {
            registrarUso(user, model, request, herramientas, primerToken[0],
                    System.currentTimeMillis() - inicio, error);
        }
    }

    // ---------- Herramientas ----------

    private Map<String, Object> ejecutar(FunctionCall llamada, AppUserDetails user,
                                         AssistantCapabilities capabilities, AssistantChatRequest request,
                                         AssistantEventSink sink) {
        try {
            return switch (llamada.name()) {
                case ToolCatalog.CONSULTAR_DATOS -> consultarDatos(llamada.args(), user, capabilities, sink);
                case ToolCatalog.ESCRIBIR_EN_FORMULARIO -> escribirEnFormulario(llamada.args(), request, capabilities, sink);
                case ToolCatalog.PROPONER_ANUNCIO -> proponerAnuncio(llamada.args(), user, capabilities, sink);
                case ToolCatalog.PROPONER_TRABAJO -> proponerTrabajo(llamada.args(), user, capabilities, sink);
                case ToolCatalog.LISTAR_MIS_CURSOS -> listarMisCursos(user, capabilities);
                default -> Map.of("ok", false, "error", "Herramienta desconocida.");
            };
        } catch (QueryNotAllowedException | BusinessException | AccessDeniedOperationException e) {
            return Map.of("ok", false, "error", e.getMessage());
        } catch (RuntimeException e) {
            log.warn("Error ejecutando la herramienta {}: {}", llamada.name(), e.getMessage());
            return Map.of("ok", false, "error", "No pude completar esa accion.");
        }
    }

    private Map<String, Object> consultarDatos(JsonNode args, AppUserDetails user,
                                               AssistantCapabilities capabilities, AssistantEventSink sink) {
        if (!capabilities.consultarDatos()) {
            throw new AccessDeniedOperationException("Tu rol no puede consultar la base de datos");
        }
        String sql = args.path("sql").asText("");
        String motivo = args.path("motivo").asText("");

        DataQueryService.QueryResult resultado = dataQueryService.run(sql, user.getRoleCode());
        auditService.record("AI_DATA_QUERY", "Assistant", null,
                recortar("Consulta del asistente: " + resultado.sql(), 1000));

        sink.emit("datos", Map.of(
                "motivo", motivo,
                "columnas", resultado.columns(),
                "filas", resultado.rows().stream().limit(FILAS_PARA_LA_VISTA).toList(),
                "total", resultado.rows().size(),
                "truncado", resultado.truncated()));

        return Map.of(
                "ok", true,
                "columnas", resultado.columns(),
                "filas", resultado.rows().stream().limit(FILAS_PARA_EL_MODELO).toList(),
                "total_filas", resultado.rows().size(),
                "truncado", resultado.truncated());
    }

    private Map<String, Object> escribirEnFormulario(JsonNode args, AssistantChatRequest request,
                                                     AssistantCapabilities capabilities, AssistantEventSink sink) {
        if (!capabilities.proponer()) {
            throw new AccessDeniedOperationException("Tu rol no puede completar formularios con el asistente");
        }
        var formulario = request.contextoSeguro().formulario();
        if (formulario == null || formulario.camposSeguros().isEmpty()) {
            throw new BusinessException("No hay un formulario abierto en la pantalla");
        }
        Set<String> permitidos = formulario.camposSeguros().stream().map(FormField::campo).collect(java.util.stream.Collectors.toSet());

        List<Map<String, String>> aplicados = new ArrayList<>();
        for (JsonNode campo : args.path("campos")) {
            String nombre = campo.path("campo").asText("");
            String valor = campo.path("valor").asText("");
            if (permitidos.contains(nombre)) {
                aplicados.add(Map.of("campo", nombre, "valor", valor));
            }
        }
        if (aplicados.isEmpty()) {
            throw new BusinessException("Ninguno de esos campos existe en el formulario abierto");
        }

        sink.emit("formulario", Map.of(
                "campos", aplicados,
                "explicacion", args.path("explicacion").asText("")));

        return Map.of("ok", true, "campos_escritos", aplicados.stream().map(c -> c.get("campo")).toList(),
                "nota", "El texto ya aparece en el formulario; el usuario lo revisa y guarda.");
    }

    private Map<String, Object> proponerAnuncio(JsonNode args, AppUserDetails user,
                                                AssistantCapabilities capabilities, AssistantEventSink sink) {
        if (!capabilities.anuncios()) {
            throw new AccessDeniedOperationException("Tu rol no puede crear anuncios");
        }
        AnnouncementProposal propuesta = new AnnouncementProposal(
                requerido(args, "titulo"),
                requerido(args, "contenido"),
                args.path("audiencia").asText("ALL"),
                args.path("prioridad").asText("NORMAL"),
                args.path("fijado").asBoolean(false),
                args.path("publicar_ahora").asBoolean(false),
                textoOpcional(args, "programar_para"),
                textoOpcional(args, "expira_el"));

        String resumen = propuesta.programarPara() != null
                ? "Anuncio programado: " + propuesta.titulo()
                : (propuesta.publicarAhora() ? "Publicar anuncio: " : "Guardar borrador: ") + propuesta.titulo();

        AssistantAction accion = guardar(user, AssistantActionType.ANNOUNCEMENT, resumen, propuesta);
        AssistantActionResponse respuesta = toResponse(accion);
        sink.emit("accion", respuesta);

        return Map.of("ok", true, "estado", "pendiente_de_confirmacion", "id", accion.getId(),
                "nota", "El usuario debe confirmar la tarjeta para que el anuncio se cree.");
    }

    private Map<String, Object> proponerTrabajo(JsonNode args, AppUserDetails user,
                                                AssistantCapabilities capabilities, AssistantEventSink sink) {
        if (!capabilities.trabajos()) {
            throw new AccessDeniedOperationException("Tu rol no puede crear trabajos");
        }
        AssignmentProposal propuesta = new AssignmentProposal(
                args.hasNonNull("curso_asignacion_id") ? args.get("curso_asignacion_id").asLong() : null,
                requerido(args, "titulo"),
                requerido(args, "descripcion"),
                args.path("tipo").asText("FILE_UPLOAD"),
                args.hasNonNull("puntaje_maximo")
                        ? java.math.BigDecimal.valueOf(args.get("puntaje_maximo").asDouble())
                        : java.math.BigDecimal.valueOf(20),
                textoOpcional(args, "fecha_inicio"),
                requerido(args, "fecha_entrega"),
                args.path("permitir_tarde").asBoolean(false),
                textoOpcional(args, "programar_para"));

        AssistantAction accion = guardar(user, AssistantActionType.ASSIGNMENT,
                "Trabajo: " + propuesta.titulo(), propuesta);
        sink.emit("accion", toResponse(accion));

        return Map.of("ok", true, "estado", "pendiente_de_confirmacion", "id", accion.getId(),
                "nota", "El docente debe confirmar la tarjeta para que el trabajo se cree.");
    }

    private Map<String, Object> listarMisCursos(AppUserDetails user, AssistantCapabilities capabilities) {
        if (!capabilities.trabajos() || user.getTeacherId() == null) {
            throw new AccessDeniedOperationException("Este usuario no tiene cursos a cargo");
        }
        return Map.of("ok", true, "cursos", coursesReader.deDocente(user.getTeacherId()));
    }

    // ---------- Acciones pendientes ----------

    @Override
    @Transactional(readOnly = true)
    public List<AssistantActionResponse> pendingActions() {
        Long userId = SecurityUtils.currentUserId();
        return actionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, AssistantActionStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public AssistantActionResponse confirm(Long actionId) {
        AppUserDetails user = SecurityUtils.currentUser();
        if (!AssistantCapabilities.of(user).confirmar()) {
            throw new AccessDeniedOperationException("Tu rol no puede confirmar acciones del asistente");
        }
        AssistantAction accion = requerirPendiente(actionId, user.getId());
        try {
            Long entidad = actionExecutor.execute(accion);
            accion.setStatus(AssistantActionStatus.CONFIRMED);
            accion.setResultEntityId(entidad);
            auditService.record("AI_ACTION_CONFIRMED", accion.getType().name(), entidad,
                    recortar(accion.getSummary(), 1000));
        } catch (RuntimeException e) {
            accion.setStatus(AssistantActionStatus.FAILED);
            accion.setError(recortar(e.getMessage(), 500));
            log.warn("No se pudo ejecutar la accion {}: {}", actionId, e.getMessage());
        }
        accion.setResolvedAt(OffsetDateTime.now());
        return toResponse(actionRepository.save(accion));
    }

    @Override
    @Transactional
    public AssistantActionResponse discard(Long actionId) {
        AssistantAction accion = requerirPendiente(actionId, SecurityUtils.currentUserId());
        accion.setStatus(AssistantActionStatus.DISCARDED);
        accion.setResolvedAt(OffsetDateTime.now());
        return toResponse(actionRepository.save(accion));
    }

    @Override
    public AssistantStatusResponse status() {
        AppUserDetails user = SecurityUtils.currentUser();
        AssistantCapabilities capabilities = AssistantCapabilities.of(user);
        boolean disponible = capabilities.chat() && properties.configured();
        String motivo = null;
        if (!capabilities.chat()) {
            motivo = "El asistente no esta habilitado para tu rol.";
        } else if (!properties.configured()) {
            motivo = "Falta configurar la clave del servicio de IA en el servidor.";
        }
        return new AssistantStatusResponse(
                disponible,
                motivo,
                user.getRoleCode().name(),
                capabilities.proponer(),
                capabilities.confirmar(),
                capabilities.consultarDatos(),
                capabilities.anuncios(),
                capabilities.trabajos(),
                DataAccessScope.describe(user.getRoleCode()));
    }

    // ---------- Apoyo ----------

    private AssistantAction requerirPendiente(Long actionId, Long userId) {
        AssistantAction accion = actionRepository.findByIdAndUserId(actionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("No encontre esa accion del asistente"));
        if (accion.getStatus() != AssistantActionStatus.PENDING) {
            throw new BusinessException("Esa accion ya fue resuelta");
        }
        return accion;
    }

    private AssistantAction guardar(AppUserDetails user, AssistantActionType tipo, String resumen, Object propuesta) {
        try {
            AssistantAction accion = AssistantAction.builder()
                    .user(userRepository.getReferenceById(user.getId()))
                    .type(tipo)
                    .summary(recortar(resumen, 300))
                    .payload(objectMapper.writeValueAsString(propuesta))
                    .status(AssistantActionStatus.PENDING)
                    .createdAt(OffsetDateTime.now())
                    .build();
            AssistantAction guardada = actionRepository.save(accion);
            auditService.record("AI_ACTION_PROPOSED", tipo.name(), guardada.getId(), recortar(resumen, 1000));
            return guardada;
        } catch (JacksonException e) {
            throw new BusinessException("No pude preparar la propuesta");
        }
    }

    private AssistantActionResponse toResponse(AssistantAction accion) {
        Map<String, Object> detalle;
        try {
            detalle = objectMapper.readValue(accion.getPayload(), new tools.jackson.core.type.TypeReference<>() {
            });
        } catch (JacksonException e) {
            detalle = Map.of();
        }
        return new AssistantActionResponse(accion.getId(), accion.getType(), accion.getSummary(), detalle,
                accion.getStatus(), accion.getResultEntityId(), accion.getError(), accion.getCreatedAt());
    }

    private List<JsonNode> contenidos(AssistantChatRequest request) {
        List<JsonNode> contents = new ArrayList<>();
        List<ChatMessage> historial = request.historialSeguro();
        int desde = Math.max(0, historial.size() - properties.historyMessages());
        for (ChatMessage mensaje : historial.subList(desde, historial.size())) {
            if (mensaje.texto() == null || mensaje.texto().isBlank()) {
                continue;
            }
            contents.add(contenido(mensaje.esUsuario() ? "user" : "model", List.of(texto(mensaje.texto()))));
        }
        contents.add(contenido("user", List.of(texto(request.mensaje()))));
        return contents;
    }

    private ObjectNode contenido(String rol, List<JsonNode> partes) {
        ObjectNode contenido = objectMapper.createObjectNode();
        contenido.put("role", rol);
        ArrayNode array = contenido.putArray("parts");
        partes.forEach(array::add);
        return contenido;
    }

    private ObjectNode texto(String valor) {
        return objectMapper.createObjectNode().put("text", valor);
    }

    private ObjectNode functionResponse(String nombre, Map<String, Object> resultado) {
        ObjectNode parte = objectMapper.createObjectNode();
        ObjectNode response = parte.putObject("functionResponse");
        response.put("name", nombre);
        response.set("response", objectMapper.valueToTree(resultado));
        return parte;
    }

    private void registrarUso(AppUserDetails user, String modelo, AssistantChatRequest request,
                              Set<String> herramientas, long primerToken, long total, String error) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO assistant_usage (user_id, role_code, model, page, tools, first_token_ms, total_ms, error)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    user.getId(), user.getRoleCode().name(), modelo,
                    recortar(request.contextoSeguro().ruta(), 160),
                    recortar(String.join(",", herramientas), 200),
                    (int) primerToken, (int) total, recortar(error, 120));
        } catch (RuntimeException e) {
            log.debug("No se pudo registrar el uso del asistente: {}", e.getMessage());
        }
    }

    private String requerido(JsonNode args, String campo) {
        String valor = args.path(campo).asText("");
        if (valor.isBlank()) {
            throw new BusinessException("Falta el campo " + campo);
        }
        return valor;
    }

    private String textoOpcional(JsonNode args, String campo) {
        String valor = args.path(campo).asText("");
        return valor.isBlank() ? null : valor;
    }

    private String recortar(String valor, int maximo) {
        if (valor == null) {
            return null;
        }
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }

}
