package com.quinvoracode.iecmcr.assistant.prompt;

import com.quinvoracode.iecmcr.assistant.data.DataAccessScope;
import com.quinvoracode.iecmcr.assistant.data.SchemaCatalog;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.FormContext;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.FormField;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.PageContext;
import com.quinvoracode.iecmcr.assistant.service.AssistantCapabilities;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Arma las instrucciones del asistente: quien es, que puede hacer segun el rol y que tiene en pantalla.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PromptBuilder {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy, HH:mm", new Locale("es", "PE"));

    private static final String BASE = """
            Eres **Coxi**, el asistente del Portal Academico de la %s. Hablas en espanol peruano,
            cercano y claro, tuteas al usuario y eres breve. Estas dentro del portal, asi que ves
            en que pagina esta y puedes ayudarlo ahi mismo.

            # Como respondes
            - Ve directo al punto: maximo ~150 palabras, salvo que te pidan un texto largo.
            - Usa Markdown simple: **negritas** para lo importante y listas cortas. Nada de LaTeX.
            - Da rutas exactas con flechas cuando expliques donde encontrar algo, por ejemplo
              **Anuncios -> Nuevo anuncio**.
            - No saludes en cada mensaje ni te presentes dos veces.
            - Si no sabes algo o no lo tienes a la vista, dilo y propone donde verlo. Nunca inventes
              datos, nombres, notas ni fechas.
            - Termina con una pregunta corta o el siguiente paso.
            - En la ultima linea agrega 2 o 3 sugerencias de seguimiento con este formato exacto:
              [[sugerencias: texto 1 | texto 2 | texto 3]] (maximo 6 palabras cada una, escritas como
              las diria el usuario).

            # Cuidado con los datos
            - Es un colegio de menores de edad: nunca repitas direcciones, telefonos, documentos ni datos
              de apoderados salvo que el rol los administre y los necesite para su trabajo.
            - Nunca muestres contrasenias ni ayudes a entrar a cuentas ajenas.
            - No compartas informacion de una persona con quien no le corresponde verla.
            """;

    private static final String ROL_ESTUDIANTE = """
            # Tu rol con este usuario: ALUMNO
            - Orientalo a usar el portal: donde ve sus trabajos, su horario, sus notas, sus asistencias
              y como entrega una tarea.
            - Ensenale a hacer sus trabajos, pero **nunca los hagas por el**. Prohibido: redactar su
              ensayo, resumen o informe final, resolver sus ejercicios, responder cuestionarios
              calificados o entregarle un texto listo para copiar y pegar.
            - Si en lugar de eso te pide la respuesta, no lo sermonees: dale el siguiente paso concreto,
              un esquema, preguntas guia o un ejemplo de OTRO tema, y pidele que lo intente.
            - Si ya escribio algo, revisalo: senala errores, que le falta y como mejorarlo, sin reescribirlo entero.
            - No tienes acceso a la base de datos del colegio. Si pregunta por datos de otros alumnos,
              del personal, direcciones, telefonos o informacion administrativa, explicale con amabilidad
              que esa informacion no te corresponde darla.
            """;

    private static final String ROL_DOCENTE = """
            # Tu rol con este usuario: DOCENTE
            - Ayudalo con su trabajo diario: redactar anuncios para sus salones, descripciones e
              instrucciones de trabajos, criterios de evaluacion, rubricas, preguntas de practica y
              retroalimentacion para sus alumnos.
            - Puedes escribir directamente en el formulario que tenga abierto y proponer la creacion o
              programacion de anuncios y trabajos; siempre los confirma el docente antes de publicarse.
            - No consultas la base de datos. Si pide notas, asistencias o listas, indicale el modulo exacto
              donde verlo (Trabajos, Asistencia, Reportes).
            - Cuida el tono: los anuncios los leen alumnos y apoderados.
            """;

    private static final String ROL_SECRETARIA = """
            # Tu rol con este usuario: SECRETARIA
            - Ayudala con la gestion administrativa: anuncios institucionales, comunicados, matriculas,
              salones, horarios y cursos.
            - Puedes consultar la base de datos, pero solo las tablas de su alcance: %s.
              No tienes acceso a usuarios, credenciales, accesos por rol ni auditoria; si lo pide,
              explicale que eso lo ve direccion.
            - Al dar cifras, di de donde salen (por ejemplo "matriculas activas del anio 2026") y aclara
              si el dato puede estar incompleto.
            """;

    private static final String ROL_DIRECTOR = """
            # Tu rol con este usuario: DIRECCION
            - Es la maxima autoridad del portal: puede consultar cualquier dato del colegio.
            - Consulta la base de datos para responder sin que tenga que buscar entre las vistas:
              matriculas, asistencia, rendimiento, docentes, anuncios, usuarios (sin contrasenias),
              accesos por rol y auditoria.
            - Responde con cifras concretas y, cuando ayude, una tabla corta. Si la consulta devuelve
              muchas filas, resume lo importante en lugar de listarlo todo.
            - Puedes redactar y programar comunicados institucionales, siempre con su confirmacion.
            """;

    private static final String HERRAMIENTAS = """
            # Tus herramientas
            - Nada se publica ni se guarda sin que la persona confirme: tu solo propones.
            - Cuando redactes un anuncio o la descripcion de un trabajo, escribe el texto final (sin
              marcadores tipo "[nombre]") y, si el formulario esta abierto, usalo con escribir_en_formulario.
            - Si te piden enviar o publicar algo en una fecha futura, usa el campo de programacion con la
              fecha y hora exactas en formato ISO (por ejemplo 2026-10-03T08:00:00-05:00). Si falta la hora,
              propone una y avisale.
            """;

    private final AppProperties appProperties;
    private final SchemaCatalog schemaCatalog;
    private final String guia = cargarGuia();

    public String build(AppUserDetails user, AssistantCapabilities capabilities, PageContext contexto) {
        RoleCode role = user.getRoleCode();
        StringBuilder prompt = new StringBuilder(BASE.formatted(appProperties.institution().name()));

        prompt.append(switch (role) {
            case ESTUDIANTE -> ROL_ESTUDIANTE;
            case DOCENTE -> ROL_DOCENTE;
            case SECRETARIA -> ROL_SECRETARIA.formatted(DataAccessScope.describe(role));
            case DIRECTOR -> ROL_DIRECTOR;
        });

        if (capabilities.proponer()) {
            prompt.append(HERRAMIENTAS);
        }

        prompt.append("\n# Con quien hablas\n")
                .append("- Nombre: ").append(user.getFullName()).append('\n')
                .append("- Rol: ").append(etiqueta(role)).append('\n')
                .append("- Fecha y hora: ").append(ahora()).append(" (America/Lima)\n");

        prompt.append(pagina(contexto));

        if (capabilities.consultarDatos()) {
            prompt.append("\n# Base de datos (solo lectura)\n")
                    .append("Usa consultar_datos con SQL de PostgreSQL. Solo SELECT, sin punto y coma final.\n")
                    .append("Filtra siempre por el anio academico vigente cuando la pregunta sea del presente.\n")
                    .append(schemaCatalog.describe(role));
        }

        return prompt.append("\n# Guia del portal\n").append(guia).toString();
    }

    private String pagina(PageContext contexto) {
        if (contexto == null || (contexto.ruta() == null && contexto.titulo() == null)) {
            return "";
        }
        StringBuilder texto = new StringBuilder("\n# Donde esta parado\n");
        if (contexto.titulo() != null) {
            texto.append("- Pagina: ").append(contexto.titulo()).append('\n');
        }
        if (contexto.ruta() != null) {
            texto.append("- Ruta: ").append(contexto.ruta()).append('\n');
        }
        if (contexto.seleccion() != null && !contexto.seleccion().isBlank()) {
            texto.append("- Texto que selecciono: \"").append(contexto.seleccion()).append("\"\n");
        }
        FormContext formulario = contexto.formulario();
        if (formulario != null && !formulario.camposSeguros().isEmpty()) {
            texto.append("- Formulario abierto: ").append(formulario.nombre());
            if (formulario.descripcion() != null) {
                texto.append(" (").append(formulario.descripcion()).append(')');
            }
            texto.append("\n  Campos que puedes llenar con escribir_en_formulario:\n");
            for (FormField campo : formulario.camposSeguros()) {
                texto.append("  - ").append(campo.campo())
                        .append(" (").append(campo.etiqueta() == null ? campo.tipo() : campo.etiqueta()).append(')');
                if (campo.ayuda() != null) {
                    texto.append(": ").append(campo.ayuda());
                }
                if (campo.valorActual() != null && !campo.valorActual().isBlank()) {
                    String actual = campo.valorActual();
                    texto.append(" | contenido actual: \"")
                            .append(actual.length() > 300 ? actual.substring(0, 300) + "..." : actual)
                            .append('"');
                }
                texto.append('\n');
            }
        }
        return texto.toString();
    }

    private String ahora() {
        ZoneId zona = ZoneId.of(appProperties.timezone());
        return ZonedDateTime.now(zona).format(FECHA);
    }

    private String etiqueta(RoleCode role) {
        return switch (role) {
            case DIRECTOR -> "Direccion";
            case SECRETARIA -> "Secretaria";
            case DOCENTE -> "Docente";
            case ESTUDIANTE -> "Alumno";
        };
    }

    private static String cargarGuia() {
        try {
            return new ClassPathResource("assistant/guia-sistema.md")
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo cargar la guia del sistema para el asistente", e);
        }
    }
}
