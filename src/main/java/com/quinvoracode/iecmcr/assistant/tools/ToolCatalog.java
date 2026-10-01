package com.quinvoracode.iecmcr.assistant.tools;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest.PageContext;
import com.quinvoracode.iecmcr.assistant.service.AssistantCapabilities;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Herramientas que se le ofrecen al modelo. Solo se declaran las que el rol tiene permitidas:
 * lo que no se declara, el modelo no lo puede llamar.
 */
@Component
@RequiredArgsConstructor
public class ToolCatalog {

    public static final String CONSULTAR_DATOS = "consultar_datos";
    public static final String ESCRIBIR_EN_FORMULARIO = "escribir_en_formulario";
    public static final String PROPONER_ANUNCIO = "proponer_anuncio";
    public static final String PROPONER_TRABAJO = "proponer_trabajo";
    public static final String LISTAR_MIS_CURSOS = "listar_mis_cursos";

    private final ObjectMapper objectMapper;

    public List<JsonNode> declarations(AssistantCapabilities capabilities, PageContext contexto) {
        List<JsonNode> tools = new ArrayList<>();

        if (capabilities.consultarDatos()) {
            tools.add(consultarDatos());
        }
        boolean formularioAbierto = contexto != null
                && contexto.formulario() != null
                && !contexto.formulario().camposSeguros().isEmpty();
        if (capabilities.proponer() && formularioAbierto) {
            tools.add(escribirEnFormulario());
        }
        if (capabilities.anuncios()) {
            tools.add(proponerAnuncio());
        }
        if (capabilities.trabajos()) {
            tools.add(listarMisCursos());
            tools.add(proponerTrabajo());
        }
        return tools;
    }

    private ObjectNode consultarDatos() {
        ObjectNode tool = declaration(CONSULTAR_DATOS,
                "Consulta de solo lectura a la base de datos del colegio. Devuelve filas en JSON. "
                        + "Usala cuando necesites cifras o listas reales; nunca inventes datos.");
        ObjectNode propiedades = propiedades(tool);
        propiedades.set("sql", campo("string",
                "Consulta SELECT de PostgreSQL, sin punto y coma final. Usa solo las tablas permitidas."));
        propiedades.set("motivo", campo("string", "En una frase, que vas a responder con esta consulta."));
        requeridos(tool, "sql", "motivo");
        return tool;
    }

    private ObjectNode escribirEnFormulario() {
        ObjectNode tool = declaration(ESCRIBIR_EN_FORMULARIO,
                "Escribe texto directamente en los campos del formulario que el usuario tiene abierto. "
                        + "El usuario puede editarlo antes de guardar.");
        ObjectNode propiedades = propiedades(tool);

        ObjectNode campos = objectMapper.createObjectNode();
        campos.put("type", "array");
        campos.put("description", "Campos a llenar con su contenido final.");
        ObjectNode item = campos.putObject("items");
        item.put("type", "object");
        ObjectNode itemProps = item.putObject("properties");
        itemProps.set("campo", campo("string", "Nombre tecnico del campo, tal como aparece en la lista de campos."));
        itemProps.set("valor", campo("string", "Contenido final del campo, listo para guardar."));
        item.putArray("required").add("campo").add("valor");

        propiedades.set("campos", campos);
        propiedades.set("explicacion", campo("string", "Que escribiste, en una frase para el usuario."));
        requeridos(tool, "campos");
        return tool;
    }

    private ObjectNode proponerAnuncio() {
        ObjectNode tool = declaration(PROPONER_ANUNCIO,
                "Propone un anuncio para que el usuario lo revise y confirme. No se publica solo. "
                        + "Sirve tambien para programar la publicacion en una fecha futura.");
        ObjectNode propiedades = propiedades(tool);
        propiedades.set("titulo", campo("string", "Titulo del anuncio, maximo 160 caracteres."));
        propiedades.set("contenido", campo("string", "Texto completo del anuncio, listo para publicar."));
        propiedades.set("audiencia", enumCampo("A quien va dirigido.",
                "ALL", "TEACHERS", "STUDENTS", "STAFF"));
        propiedades.set("prioridad", enumCampo("Prioridad del anuncio.",
                "LOW", "NORMAL", "HIGH", "URGENT"));
        propiedades.set("fijado", campo("boolean", "true si debe quedar fijado arriba del muro."));
        propiedades.set("publicar_ahora", campo("boolean",
                "true para publicarlo apenas el usuario confirme; false para dejarlo en borrador."));
        propiedades.set("programar_para", campo("string",
                "Fecha y hora de publicacion automatica en ISO-8601 con zona, por ejemplo 2026-10-03T08:00:00-05:00."));
        propiedades.set("expira_el", campo("string", "Fecha y hora en que deja de mostrarse, en ISO-8601."));
        requeridos(tool, "titulo", "contenido", "audiencia");
        return tool;
    }

    private ObjectNode proponerTrabajo() {
        ObjectNode tool = declaration(PROPONER_TRABAJO,
                "Propone un trabajo o tarea para un curso del docente. Queda pendiente de confirmacion.");
        ObjectNode propiedades = propiedades(tool);
        propiedades.set("curso_asignacion_id", campo("integer",
                "Id de la asignacion curso-salon. Obtenlo con listar_mis_cursos si no lo tienes."));
        propiedades.set("titulo", campo("string", "Titulo del trabajo."));
        propiedades.set("descripcion", campo("string", "Instrucciones completas para el alumno."));
        propiedades.set("tipo", enumCampo("Tipo de entrega: archivo, enlace o ambos.", "FILE_UPLOAD", "LINK", "MIXED"));
        propiedades.set("puntaje_maximo", campo("number", "Nota maxima, entre 1 y 100. Por defecto 20."));
        propiedades.set("fecha_inicio", campo("string", "Inicio en ISO-8601 con zona."));
        propiedades.set("fecha_entrega", campo("string", "Fecha limite de entrega en ISO-8601 con zona."));
        propiedades.set("permitir_tarde", campo("boolean", "true si acepta entregas despues de la fecha."));
        propiedades.set("programar_para", campo("string",
                "Fecha y hora de publicacion automatica en ISO-8601. Si se omite, queda en borrador."));
        requeridos(tool, "titulo", "descripcion", "fecha_entrega");
        return tool;
    }

    private ObjectNode listarMisCursos() {
        ObjectNode tool = declaration(LISTAR_MIS_CURSOS,
                "Lista los cursos y salones a cargo del docente con el id que necesita proponer_trabajo.");
        propiedades(tool);
        return tool;
    }

    private ObjectNode declaration(String name, String description) {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", name);
        tool.put("description", description);
        ObjectNode parameters = tool.putObject("parameters");
        parameters.put("type", "object");
        parameters.putObject("properties");
        return tool;
    }

    private ObjectNode propiedades(ObjectNode tool) {
        return (ObjectNode) tool.get("parameters").get("properties");
    }

    private void requeridos(ObjectNode tool, String... nombres) {
        var required = ((ObjectNode) tool.get("parameters")).putArray("required");
        for (String nombre : nombres) {
            required.add(nombre);
        }
    }

    private ObjectNode campo(String tipo, String descripcion) {
        ObjectNode campo = objectMapper.createObjectNode();
        campo.put("type", tipo);
        campo.put("description", descripcion);
        return campo;
    }

    private ObjectNode enumCampo(String descripcion, String... valores) {
        ObjectNode campo = campo("string", descripcion);
        var array = campo.putArray("enum");
        for (String valor : valores) {
            array.add(valor);
        }
        return campo;
    }
}
