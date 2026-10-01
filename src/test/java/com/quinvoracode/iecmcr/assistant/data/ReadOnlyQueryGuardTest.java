package com.quinvoracode.iecmcr.assistant.data;

import com.quinvoracode.iecmcr.assistant.data.ReadOnlyQueryGuard.QueryNotAllowedException;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReadOnlyQueryGuardTest {

    private final ReadOnlyQueryGuard guard = new ReadOnlyQueryGuard();

    @Test
    @DisplayName("acepta un SELECT sobre tablas del rol y le agrega el limite de filas")
    void aceptaSelectPermitido() {
        String sql = guard.sanitize("SELECT s.id FROM students s JOIN persons p ON p.id = s.person_id",
                RoleCode.SECRETARIA, 50);

        assertThat(sql).startsWith("SELECT * FROM (").endsWith("LIMIT 50");
    }

    @Test
    @DisplayName("permite CTE porque el alias no es una tabla real")
    void aceptaCte() {
        String sql = guard.sanitize("WITH activos AS (SELECT id FROM students WHERE status = 'ACTIVE') "
                + "SELECT COUNT(*) FROM activos", RoleCode.DIRECTOR, 10);

        assertThat(sql).contains("activos");
    }

    @ParameterizedTest
    @DisplayName("rechaza cualquier intento de escritura o de leer mas de la cuenta")
    @ValueSource(strings = {
            "DELETE FROM students",
            "UPDATE students SET status = 'INACTIVE'",
            "SELECT id FROM students; DROP TABLE students",
            "SELECT pg_sleep(10)",
            "SELECT * FROM students INTO OUTFILE '/tmp/x'",
            "INSERT INTO students (id) VALUES (1)",
            "SELECT current_setting('is_superuser')",
            "SELECT * FROM information_schema.tables"
    })
    void rechazaPeligrosos(String sql) {
        assertThatThrownBy(() -> guard.sanitize(sql, RoleCode.DIRECTOR, 100))
                .isInstanceOf(QueryNotAllowedException.class);
    }

    @Test
    @DisplayName("secretaria no alcanza las tablas reservadas a direccion")
    void secretariaNoVeAuditoria() {
        assertThatThrownBy(() -> guard.sanitize("SELECT * FROM audit_logs", RoleCode.SECRETARIA, 100))
                .isInstanceOf(QueryNotAllowedException.class)
                .hasMessageContaining("audit_logs");
    }

    @Test
    @DisplayName("direccion si consulta la auditoria")
    void direccionVeAuditoria() {
        assertThat(guard.sanitize("SELECT action FROM audit_logs", RoleCode.DIRECTOR, 100)).contains("audit_logs");
    }

    @Test
    @DisplayName("docentes y alumnos no consultan la base de datos")
    void rolesSinConsulta() {
        assertThatThrownBy(() -> guard.sanitize("SELECT 1 FROM students", RoleCode.DOCENTE, 10))
                .isInstanceOf(QueryNotAllowedException.class);
        assertThatThrownBy(() -> guard.sanitize("SELECT 1 FROM students", RoleCode.ESTUDIANTE, 10))
                .isInstanceOf(QueryNotAllowedException.class);
    }

    @Test
    @DisplayName("nunca devuelve columnas de credenciales")
    void rechazaCredenciales() {
        assertThatThrownBy(() -> guard.sanitize("SELECT password_hash FROM users", RoleCode.DIRECTOR, 10))
                .isInstanceOf(QueryNotAllowedException.class);
        assertThatThrownBy(() -> guard.checkColumns(java.util.List.of("id", "password_hash")))
                .isInstanceOf(QueryNotAllowedException.class);
    }

    @Test
    @DisplayName("los comentarios no sirven para esconder instrucciones")
    void ignoraComentarios() {
        assertThatThrownBy(() -> guard.sanitize("SELECT id FROM students -- \n; DROP TABLE students",
                RoleCode.DIRECTOR, 10)).isInstanceOf(QueryNotAllowedException.class);
    }
}
