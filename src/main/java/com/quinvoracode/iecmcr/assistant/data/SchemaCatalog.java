package com.quinvoracode.iecmcr.assistant.data;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Describe al modelo las tablas que puede consultar, leyendo el esquema real de PostgreSQL.
 * Asi el SQL que propone usa columnas que existen de verdad.
 */
@Service
@RequiredArgsConstructor
public class SchemaCatalog {

    private static final Set<String> COLUMNAS_TECNICAS = Set.of("created_by", "updated_by", "version");

    private static final String RELACIONES = """
            Relaciones utiles:
            - students.person_id -> persons.id (nombres y datos de contacto estan en persons)
            - teachers.person_id -> persons.id
            - enrollments.student_id -> students.id, enrollments.section_id -> sections.id
            - sections.grade_id -> grades.id, sections.academic_year_id -> academic_years.id
            - course_assignments une courses, sections y teachers
            - assignments.course_assignment_id -> course_assignments.id
            - submissions.assignment_id -> assignments.id, submissions.student_id -> students.id
            - attendance_records.attendance_session_id -> attendance_sessions.id
            - vw_assistant_users.person_id -> persons.id (vista de usuarios sin contrasenias)
            Estados frecuentes: students.status y enrollments.status usan 'ACTIVE'/'INACTIVE';
            assignments.status y announcements.status usan 'DRAFT'/'PUBLISHED'/'ARCHIVED';
            attendance_records.status usa 'PRESENT', 'LATE', 'ABSENT', 'EXCUSED'.
            """;

    private final JdbcTemplate jdbcTemplate;
    private final Map<RoleCode, String> cache = new ConcurrentHashMap<>();

    public String describe(RoleCode role) {
        return cache.computeIfAbsent(role, this::build);
    }

    private String build(RoleCode role) {
        Set<String> tablas = DataAccessScope.tablesFor(role);
        if (tablas.isEmpty()) {
            return "";
        }

        String marcadores = String.join(",", tablas.stream().map(t -> "?").toList());
        List<Map<String, Object>> filas = jdbcTemplate.queryForList("""
                SELECT table_name, column_name
                FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name IN (%s)
                ORDER BY table_name, ordinal_position
                """.formatted(marcadores), tablas.toArray());

        Map<String, List<String>> porTabla = new LinkedHashMap<>();
        for (Map<String, Object> fila : filas) {
            String tabla = String.valueOf(fila.get("table_name"));
            String columna = String.valueOf(fila.get("column_name"));
            if (COLUMNAS_TECNICAS.contains(columna)) {
                continue;
            }
            porTabla.computeIfAbsent(tabla, key -> new java.util.ArrayList<>()).add(columna);
        }

        StringBuilder texto = new StringBuilder("Tablas disponibles para este rol:\n");
        porTabla.forEach((tabla, columnas) -> texto.append("- ")
                .append(tabla)
                .append("(")
                .append(String.join(", ", columnas))
                .append(")\n"));
        return texto.append("\n").append(RELACIONES).toString();
    }
}
