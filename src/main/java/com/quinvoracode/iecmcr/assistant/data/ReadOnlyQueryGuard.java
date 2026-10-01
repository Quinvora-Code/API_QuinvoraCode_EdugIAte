package com.quinvoracode.iecmcr.assistant.data;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Revisa la consulta que propone el modelo antes de tocar la base de datos.
 * Solo deja pasar un SELECT, sobre las tablas que el rol puede ver y con un limite de filas.
 */
@Component
public class ReadOnlyQueryGuard {

    private static final Pattern COMENTARIO_LINEA = Pattern.compile("--[^\\n]*");
    private static final Pattern COMENTARIO_BLOQUE = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern INICIO_VALIDO = Pattern.compile("^\\s*(select|with)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PROHIBIDO = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|create|truncate|grant|revoke|copy|call|do|merge|vacuum|analyze"
                    + "|refresh|listen|notify|lock|begin|commit|rollback|savepoint|set|reset|prepare|execute|explain"
                    + "|into|nextval|setval|dblink|pg_sleep|pg_read_file|pg_ls_dir|lo_import|lo_export"
                    + "|current_setting|pg_catalog|information_schema|pg_authid|pg_shadow)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLAS = Pattern.compile(
            "\\b(?:from|join)\\s+([a-zA-Z_][a-zA-Z0-9_]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ALIAS_CTE = Pattern.compile(
            "\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s+as\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Pattern COLUMNA_SENSIBLE = Pattern.compile(
            "(password|contrasenia|secret|token|hash)", Pattern.CASE_INSENSITIVE);

    /**
     * Devuelve la consulta lista para ejecutar o lanza {@link QueryNotAllowedException} con el motivo.
     */
    public String sanitize(String rawSql, RoleCode role, int maxRows) {
        if (rawSql == null || rawSql.isBlank()) {
            throw new QueryNotAllowedException("La consulta llego vacia.");
        }
        if (!DataAccessScope.allowsQueries(role)) {
            throw new QueryNotAllowedException("Este rol no puede consultar la base de datos.");
        }

        String sql = COMENTARIO_BLOQUE.matcher(COMENTARIO_LINEA.matcher(rawSql).replaceAll(" ")).replaceAll(" ")
                .replace('\n', ' ')
                .trim();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        if (sql.contains(";")) {
            throw new QueryNotAllowedException("Solo puedo ejecutar una consulta a la vez.");
        }
        if (!INICIO_VALIDO.matcher(sql).find()) {
            throw new QueryNotAllowedException("Solo puedo ejecutar consultas de lectura (SELECT).");
        }
        Matcher prohibido = PROHIBIDO.matcher(sql);
        if (prohibido.find()) {
            throw new QueryNotAllowedException(
                    "La consulta usa una instruccion no permitida: " + prohibido.group(1).toUpperCase(Locale.ROOT) + ".");
        }
        if (COLUMNA_SENSIBLE.matcher(sql).find()) {
            throw new QueryNotAllowedException("No puedo consultar credenciales ni datos de acceso.");
        }

        Set<String> permitidas = DataAccessScope.tablesFor(role);
        Set<String> alias = new HashSet<>();
        Matcher cte = ALIAS_CTE.matcher(sql);
        while (cte.find()) {
            alias.add(cte.group(1).toLowerCase(Locale.ROOT));
        }

        Matcher tablas = TABLAS.matcher(sql);
        boolean alguna = false;
        while (tablas.find()) {
            String tabla = tablas.group(1).toLowerCase(Locale.ROOT);
            alguna = true;
            if (!permitidas.contains(tabla) && !alias.contains(tabla)) {
                throw new QueryNotAllowedException("Tu rol no tiene acceso a la tabla '" + tabla + "'.");
            }
        }
        if (!alguna) {
            throw new QueryNotAllowedException("La consulta no indica de que tabla leer.");
        }

        return "SELECT * FROM (" + sql + ") AS resultado_asistente LIMIT " + maxRows;
    }

    /** Los nombres de columna devueltos tampoco pueden exponer credenciales. */
    public void checkColumns(Iterable<String> columns) {
        for (String column : columns) {
            if (COLUMNA_SENSIBLE.matcher(column).find()) {
                throw new QueryNotAllowedException("La consulta devuelve datos de acceso y fue descartada.");
            }
        }
    }

    public static class QueryNotAllowedException extends RuntimeException {
        public QueryNotAllowedException(String message) {
            super(message);
        }
    }
}
