-- Publicacion programada de anuncios y trabajos
ALTER TABLE announcements ADD COLUMN scheduled_at TIMESTAMPTZ;
ALTER TABLE assignments ADD COLUMN scheduled_at TIMESTAMPTZ;

CREATE INDEX ix_announcements_scheduled ON announcements (status, scheduled_at)
    WHERE scheduled_at IS NOT NULL;
CREATE INDEX ix_assignments_scheduled ON assignments (status, scheduled_at)
    WHERE scheduled_at IS NOT NULL;

-- Acciones propuestas por el asistente: nunca se ejecutan sin confirmacion de una persona
CREATE TABLE assistant_actions (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users (id),
    type              VARCHAR(40)  NOT NULL,
    summary           VARCHAR(300) NOT NULL,
    payload           TEXT         NOT NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    result_entity_id  BIGINT,
    error             VARCHAR(500),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at       TIMESTAMPTZ,
    CONSTRAINT ck_assistant_actions_status CHECK (status IN ('PENDING', 'CONFIRMED', 'DISCARDED', 'FAILED', 'EXPIRED'))
);

CREATE INDEX ix_assistant_actions_user ON assistant_actions (user_id, status, created_at DESC);

-- Uso del asistente: metricas sin contenido de las conversaciones
CREATE TABLE assistant_usage (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT      REFERENCES users (id),
    role_code       VARCHAR(20) NOT NULL,
    model           VARCHAR(60),
    page            VARCHAR(160),
    tools           VARCHAR(200),
    first_token_ms  INTEGER,
    total_ms        INTEGER,
    error           VARCHAR(120),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_assistant_usage_created ON assistant_usage (created_at DESC);

-- Modulos del asistente: direccion los administra desde Control de Accesos
INSERT INTO app_modules (code, name, description, category, frontend_path, icon, display_order, configurable) VALUES
    ('AI_ASSISTANT',   'Asistente IA',    'Asistente conversacional del portal',                  'GENERAL', NULL, 'sparkles', 40, TRUE),
    ('AI_DATA_QUERY',  'Consultas con IA', 'Preguntas sobre los datos del colegio al asistente',  'GENERAL', NULL, 'database', 50, TRUE);

-- AI_ASSISTANT: ver = usar el chat, crear = pedir borradores y acciones, actualizar = confirmar acciones
INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id,
       m.id,
       TRUE,
       r.code <> 'ESTUDIANTE',
       r.code <> 'ESTUDIANTE',
       FALSE
FROM roles r
CROSS JOIN app_modules m
WHERE m.code = 'AI_ASSISTANT';

-- AI_DATA_QUERY: solo direccion y secretaria consultan datos; cada una ve lo que su rol permite
INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id,
       m.id,
       r.code IN ('DIRECTOR', 'SECRETARIA'),
       FALSE,
       FALSE,
       FALSE
FROM roles r
CROSS JOIN app_modules m
WHERE m.code = 'AI_DATA_QUERY';

-- Vista segura de usuarios para el asistente: nunca expone el hash de la contrasenia
CREATE VIEW vw_assistant_users AS
SELECT u.id,
       u.username,
       u.email,
       u.status,
       u.must_change_password,
       u.failed_attempts,
       u.locked_until,
       u.last_login_at,
       u.person_id,
       r.code AS role_code,
       u.created_at
FROM users u
JOIN roles r ON r.id = u.role_id;
