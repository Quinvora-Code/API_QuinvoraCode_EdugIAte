package com.quinvoracode.iecmcr.assistant.data;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;

import java.util.Set;

/**
 * Tablas que el asistente puede leer segun el rol. Refleja lo que cada rol ya ve en sus modulos:
 * el asistente nunca abre informacion que el usuario no podria abrir navegando el portal.
 */
public final class DataAccessScope {

    /** Catalogo academico comun a direccion y secretaria. */
    private static final Set<String> ADMINISTRATIVE = Set.of(
            "persons", "students", "teachers",
            "grades", "sections", "courses", "course_assignments", "schedule_slots",
            "academic_years", "academic_periods",
            "enrollments", "promotion_batches", "promotion_batch_items",
            "attendance_settings", "attendance_sessions", "attendance_records",
            "assignments", "submissions", "quizzes", "quiz_attempts",
            "announcements", "announcement_targets"
    );

    /** Direccion suma gobierno del sistema: usuarios (vista sin contrasenias), accesos y auditoria. */
    private static final Set<String> DIRECTOR_ONLY = Set.of(
            "vw_assistant_users", "roles", "app_modules", "role_module_permissions",
            "audit_logs", "announcement_reads", "notifications"
    );

    private DataAccessScope() {
    }

    public static boolean allowsQueries(RoleCode role) {
        return role == RoleCode.DIRECTOR || role == RoleCode.SECRETARIA;
    }

    public static Set<String> tablesFor(RoleCode role) {
        return switch (role) {
            case DIRECTOR -> union(ADMINISTRATIVE, DIRECTOR_ONLY);
            case SECRETARIA -> ADMINISTRATIVE;
            case DOCENTE, ESTUDIANTE -> Set.of();
        };
    }

    /** Resumen legible del alcance, para explicarselo al modelo y al usuario. */
    public static String describe(RoleCode role) {
        return switch (role) {
            case DIRECTOR -> "todas las tablas academicas y administrativas, usuarios (sin contrasenias), "
                    + "accesos por rol y bitacora de auditoria";
            case SECRETARIA -> "alumnos, docentes, matriculas, salones, cursos, horarios, asistencias, "
                    + "trabajos, entregas y anuncios";
            case DOCENTE, ESTUDIANTE -> "ninguna: este rol no consulta la base de datos";
        };
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        return Set.copyOf(java.util.stream.Stream.concat(first.stream(), second.stream()).toList());
    }
}
