package com.quinvoracode.iecmcr.assistant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Consulta al asistente junto con lo que el usuario tiene en pantalla.
 */
public record AssistantChatRequest(
        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 4000)
        String mensaje,

        List<ChatMessage> historial,

        @Valid
        PageContext contexto,

        boolean profundo
) {

    public List<ChatMessage> historialSeguro() {
        return historial == null ? List.of() : historial;
    }

    public PageContext contextoSeguro() {
        return contexto == null ? PageContext.vacio() : contexto;
    }

    /** Turno previo de la conversacion. */
    public record ChatMessage(String rol, @Size(max = 8000) String texto) {

        public boolean esUsuario() {
            return !"model".equalsIgnoreCase(rol);
        }
    }

    /** Pagina del portal donde esta parado el usuario. */
    public record PageContext(
            @Size(max = 200) String ruta,
            @Size(max = 160) String titulo,
            @Size(max = 60) String modulo,
            @Size(max = 4000) String seleccion,
            Long cursoAsignacionId,
            @Valid FormContext formulario
    ) {

        public static PageContext vacio() {
            return new PageContext(null, null, null, null, null, null);
        }
    }

    /** Formulario abierto, para que el asistente pueda escribir directamente en sus campos. */
    public record FormContext(
            @Size(max = 60) String nombre,
            @Size(max = 200) String descripcion,
            @Valid List<FormField> campos
    ) {

        public List<FormField> camposSeguros() {
            return campos == null ? List.of() : campos;
        }
    }

    public record FormField(
            @Size(max = 60) String campo,
            @Size(max = 80) String etiqueta,
            @Size(max = 30) String tipo,
            @Size(max = 2000) String valorActual,
            @Size(max = 200) String ayuda
    ) {
    }
}
