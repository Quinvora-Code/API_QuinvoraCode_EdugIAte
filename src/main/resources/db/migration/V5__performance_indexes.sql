-- Indices para las consultas que mas se repiten cuando muchos alumnos usan el portal a la vez.
-- Cada indice corresponde a una consulta concreta del API; los que quedan cubiertos por uno compuesto
-- con la misma columna inicial se eliminan para no encarecer las escrituras.

-- Login: WHERE LOWER(username) = ? OR LOWER(email) = ?  (antes recorria toda la tabla de usuarios)
CREATE INDEX IF NOT EXISTS ix_users_username_lower ON users (lower(username));
CREATE INDEX IF NOT EXISTS ix_users_email_lower ON users (lower(email)) WHERE email IS NOT NULL;

-- Campana de notificaciones: ultimas por fecha y contador de no leidas
CREATE INDEX IF NOT EXISTS ix_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_notifications_user_unread ON notifications (user_id) WHERE read_at IS NULL;
DROP INDEX IF EXISTS idx_notifications_user;

-- Anuncios: destinatarios por tipo, lecturas por usuario y feed de publicados
CREATE INDEX IF NOT EXISTS ix_announcement_targets_target ON announcement_targets (target_type, target_id);
CREATE INDEX IF NOT EXISTS ix_announcement_reads_user ON announcement_reads (user_id, announcement_id);
CREATE INDEX IF NOT EXISTS ix_announcements_feed ON announcements (pinned DESC, published_at DESC)
    WHERE status = 'PUBLISHED';

-- Adjuntos de trabajos y entregas (se leen en cada detalle y en cada descarga)
CREATE INDEX IF NOT EXISTS ix_assignment_attachments_assignment ON assignment_attachments (assignment_id);
CREATE INDEX IF NOT EXISTS ix_assignment_attachments_file ON assignment_attachments (file_id) WHERE file_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_submission_attachments_submission ON submission_attachments (submission_id);
CREATE INDEX IF NOT EXISTS ix_submission_attachments_file ON submission_attachments (file_id) WHERE file_id IS NOT NULL;

-- Cuestionarios: llaves foraneas usadas al validar y al borrar en cascada
CREATE INDEX IF NOT EXISTS ix_quiz_attempts_quiz ON quiz_attempts (quiz_id);
CREATE INDEX IF NOT EXISTS ix_quiz_answers_question ON quiz_answers (quiz_question_id);
CREATE INDEX IF NOT EXISTS ix_quiz_answer_options_option ON quiz_answer_options (quiz_option_id);

-- Entregas: resumen del alumno por estado y entregas por revisar del docente
CREATE INDEX IF NOT EXISTS ix_submissions_student_status ON submissions (student_id, status);
CREATE INDEX IF NOT EXISTS ix_submissions_pending_review ON submissions (assignment_id) WHERE status = 'SUBMITTED';
DROP INDEX IF EXISTS idx_submissions_student;
DROP INDEX IF EXISTS idx_submissions_status;

-- Matriculas activas de un salon (nominas, notificaciones, dashboards)
CREATE INDEX IF NOT EXISTS ix_enrollments_section_status ON enrollments (section_id, status);
DROP INDEX IF EXISTS idx_enrollments_section;

-- Asistencias de un alumno con su sesion (dashboard y "Mis asistencias")
CREATE INDEX IF NOT EXISTS ix_attendance_records_student_session ON attendance_records (student_id, attendance_session_id);
DROP INDEX IF EXISTS idx_attendance_records_student;
CREATE INDEX IF NOT EXISTS ix_attendance_sessions_slot ON attendance_sessions (schedule_slot_id) WHERE schedule_slot_id IS NOT NULL;

-- Llaves foraneas de salones
CREATE INDEX IF NOT EXISTS ix_sections_grade ON sections (grade_id);
CREATE INDEX IF NOT EXISTS ix_sections_tutor ON sections (tutor_teacher_id) WHERE tutor_teacher_id IS NOT NULL;

-- Limpieza diaria de tokens de refresco
CREATE INDEX IF NOT EXISTS ix_refresh_tokens_expires ON refresh_tokens (expires_at);

ANALYZE users;
ANALYZE notifications;
ANALYZE submissions;
ANALYZE enrollments;
ANALYZE attendance_records;
