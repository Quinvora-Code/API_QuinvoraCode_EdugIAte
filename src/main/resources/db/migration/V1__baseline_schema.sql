CREATE TABLE persons (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_type       VARCHAR(20)  NOT NULL DEFAULT 'DNI',
    document_number     VARCHAR(20)  NOT NULL,
    first_name          VARCHAR(80)  NOT NULL,
    paternal_surname    VARCHAR(80)  NOT NULL,
    maternal_surname    VARCHAR(80),
    birth_date          DATE,
    gender              VARCHAR(20),
    phone               VARCHAR(25),
    email               VARCHAR(120),
    address             VARCHAR(200),
    photo_file_id       BIGINT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by          BIGINT,
    updated_by          BIGINT,
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_persons_document UNIQUE (document_type, document_number),
    CONSTRAINT ck_persons_document_type CHECK (document_type IN ('DNI', 'CARNET_EXTRANJERIA', 'PASAPORTE', 'CEDULA')),
    CONSTRAINT ck_persons_gender CHECK (gender IS NULL OR gender IN ('MASCULINO', 'FEMENINO', 'OTRO'))
);
CREATE INDEX idx_persons_surnames ON persons (paternal_surname, maternal_surname, first_name);

CREATE TABLE roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(30)  NOT NULL UNIQUE,
    name        VARCHAR(60)  NOT NULL,
    description VARCHAR(200),
    system_role BOOLEAN      NOT NULL DEFAULT TRUE,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_roles_code CHECK (code IN ('DIRECTOR', 'SECRETARIA', 'DOCENTE', 'ESTUDIANTE'))
);

CREATE TABLE app_modules (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code          VARCHAR(60)  NOT NULL UNIQUE,
    name          VARCHAR(80)  NOT NULL,
    description   VARCHAR(200),
    category      VARCHAR(40)  NOT NULL,
    frontend_path VARCHAR(120),
    icon          VARCHAR(60),
    display_order INTEGER      NOT NULL DEFAULT 0,
    configurable  BOOLEAN      NOT NULL DEFAULT TRUE,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    BIGINT,
    updated_by    BIGINT,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_app_modules_category CHECK (category IN ('GENERAL', 'ALUMNO', 'DOCENTE', 'ADMINISTRACION', 'DIRECCION'))
);

CREATE TABLE role_module_permissions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role_id    BIGINT      NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    module_id  BIGINT      NOT NULL REFERENCES app_modules (id) ON DELETE CASCADE,
    can_view   BOOLEAN     NOT NULL DEFAULT FALSE,
    can_create BOOLEAN     NOT NULL DEFAULT FALSE,
    can_update BOOLEAN     NOT NULL DEFAULT FALSE,
    can_delete BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by BIGINT,
    updated_by BIGINT,
    version    BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_role_module UNIQUE (role_id, module_id)
);

CREATE TABLE users (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username              VARCHAR(60)  NOT NULL UNIQUE,
    email                 VARCHAR(120) UNIQUE,
    password_hash         VARCHAR(120) NOT NULL,
    person_id             BIGINT       NOT NULL REFERENCES persons (id),
    role_id               BIGINT       NOT NULL REFERENCES roles (id),
    status                VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    must_change_password  BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts       INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    password_changed_at   TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_by            BIGINT,
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED'))
);
CREATE INDEX idx_users_role ON users (role_id);
CREATE INDEX idx_users_person ON users (person_id);

CREATE TABLE file_objects (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    original_name VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(160) NOT NULL UNIQUE,
    relative_path VARCHAR(300) NOT NULL,
    content_type  VARCHAR(120) NOT NULL,
    extension     VARCHAR(12)  NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    checksum      VARCHAR(64),
    scope         VARCHAR(40)  NOT NULL,
    uploaded_by   BIGINT       REFERENCES users (id),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_file_objects_scope CHECK (scope IN ('ASSIGNMENT', 'SUBMISSION', 'ANNOUNCEMENT', 'PROFILE_PHOTO', 'GENERAL'))
);
CREATE INDEX idx_file_objects_scope ON file_objects (scope);

ALTER TABLE persons ADD CONSTRAINT fk_persons_photo FOREIGN KEY (photo_file_id) REFERENCES file_objects (id);

CREATE TABLE refresh_tokens (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(100) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ  NOT NULL,
    revoked_at TIMESTAMPTZ,
    user_agent VARCHAR(255),
    ip_address VARCHAR(60),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE students (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    person_id             BIGINT      NOT NULL UNIQUE REFERENCES persons (id),
    student_code          VARCHAR(20) NOT NULL UNIQUE,
    status                VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    admission_date        DATE,
    guardian_name         VARCHAR(160),
    guardian_phone        VARCHAR(25),
    guardian_email        VARCHAR(120),
    guardian_relationship VARCHAR(40),
    observations          VARCHAR(500),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_by            BIGINT,
    version               BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_students_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'GRADUATED', 'WITHDRAWN'))
);

CREATE TABLE teachers (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    person_id    BIGINT      NOT NULL UNIQUE REFERENCES persons (id),
    teacher_code VARCHAR(20) NOT NULL UNIQUE,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    specialty    VARCHAR(120),
    hire_date    DATE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_by   BIGINT,
    version      BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_teachers_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE academic_years (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    year       INTEGER     NOT NULL UNIQUE,
    name       VARCHAR(60) NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'PLANNING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by BIGINT,
    updated_by BIGINT,
    version    BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_academic_years_status CHECK (status IN ('PLANNING', 'ACTIVE', 'CLOSED')),
    CONSTRAINT ck_academic_years_dates CHECK (end_date > start_date)
);

CREATE TABLE academic_periods (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    academic_year_id BIGINT      NOT NULL REFERENCES academic_years (id) ON DELETE CASCADE,
    name             VARCHAR(60) NOT NULL,
    ordinal          INTEGER     NOT NULL,
    start_date       DATE        NOT NULL,
    end_date         DATE        NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by       BIGINT,
    updated_by       BIGINT,
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_academic_periods UNIQUE (academic_year_id, ordinal),
    CONSTRAINT ck_academic_periods_dates CHECK (end_date > start_date)
);

CREATE TABLE grades (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code          VARCHAR(10) NOT NULL UNIQUE,
    name          VARCHAR(40) NOT NULL,
    level         VARCHAR(20) NOT NULL DEFAULT 'SECUNDARIA',
    ordinal       INTEGER     NOT NULL,
    active        BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    BIGINT,
    updated_by    BIGINT,
    version       BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_grades_level CHECK (level IN ('PRIMARIA', 'SECUNDARIA'))
);

CREATE TABLE courses (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    description VARCHAR(400),
    area        VARCHAR(80),
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE sections (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    academic_year_id BIGINT      NOT NULL REFERENCES academic_years (id),
    grade_id         BIGINT      NOT NULL REFERENCES grades (id),
    name             VARCHAR(10) NOT NULL,
    capacity         INTEGER     NOT NULL DEFAULT 35,
    room             VARCHAR(40),
    floor            VARCHAR(30),
    shift            VARCHAR(20) NOT NULL DEFAULT 'MANANA',
    tutor_teacher_id BIGINT      REFERENCES teachers (id),
    active           BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by       BIGINT,
    updated_by       BIGINT,
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_sections UNIQUE (academic_year_id, grade_id, name),
    CONSTRAINT ck_sections_shift CHECK (shift IN ('MANANA', 'TARDE', 'NOCHE')),
    CONSTRAINT ck_sections_capacity CHECK (capacity > 0)
);
CREATE INDEX idx_sections_year ON sections (academic_year_id);

CREATE TABLE course_assignments (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id   BIGINT      NOT NULL REFERENCES sections (id) ON DELETE CASCADE,
    course_id    BIGINT      NOT NULL REFERENCES courses (id),
    teacher_id   BIGINT      NOT NULL REFERENCES teachers (id),
    weekly_hours INTEGER     NOT NULL DEFAULT 2,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_by   BIGINT,
    version      BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_course_assignments UNIQUE (section_id, course_id)
);
CREATE INDEX idx_course_assignments_teacher ON course_assignments (teacher_id);
CREATE INDEX idx_course_assignments_section ON course_assignments (section_id);

CREATE TABLE schedule_slots (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_assignment_id BIGINT      NOT NULL REFERENCES course_assignments (id) ON DELETE CASCADE,
    day_of_week          VARCHAR(12) NOT NULL,
    start_time           TIME        NOT NULL,
    end_time             TIME        NOT NULL,
    room                 VARCHAR(40),
    floor                VARCHAR(30),
    active               BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by           BIGINT,
    updated_by           BIGINT,
    version              BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_schedule_slots_day CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_schedule_slots_time CHECK (end_time > start_time)
);
CREATE INDEX idx_schedule_slots_assignment ON schedule_slots (course_assignment_id);
CREATE INDEX idx_schedule_slots_day ON schedule_slots (day_of_week);

CREATE TABLE enrollments (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id       BIGINT      NOT NULL REFERENCES students (id),
    section_id       BIGINT      NOT NULL REFERENCES sections (id),
    academic_year_id BIGINT      NOT NULL REFERENCES academic_years (id),
    enrollment_date  DATE        NOT NULL DEFAULT CURRENT_DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    final_result     VARCHAR(20),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by       BIGINT,
    updated_by       BIGINT,
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_enrollments UNIQUE (student_id, academic_year_id),
    CONSTRAINT ck_enrollments_status CHECK (status IN ('ACTIVE', 'TRANSFERRED', 'WITHDRAWN', 'CLOSED')),
    CONSTRAINT ck_enrollments_result CHECK (final_result IS NULL OR final_result IN ('PROMOTED', 'RETAINED', 'PENDING'))
);
CREATE INDEX idx_enrollments_section ON enrollments (section_id);
CREATE INDEX idx_enrollments_year ON enrollments (academic_year_id);

CREATE TABLE promotion_batches (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source_academic_year_id BIGINT    NOT NULL REFERENCES academic_years (id),
    target_academic_year_id BIGINT    NOT NULL REFERENCES academic_years (id),
    source_section_id     BIGINT      NOT NULL REFERENCES sections (id),
    target_section_id     BIGINT      NOT NULL REFERENCES sections (id),
    promoted_count        INTEGER     NOT NULL DEFAULT 0,
    retained_count        INTEGER     NOT NULL DEFAULT 0,
    notes                 VARCHAR(400),
    executed_by           BIGINT      REFERENCES users (id),
    executed_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    version               BIGINT      NOT NULL DEFAULT 0
);

CREATE TABLE promotion_batch_items (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    promotion_batch_id  BIGINT      NOT NULL REFERENCES promotion_batches (id) ON DELETE CASCADE,
    student_id          BIGINT      NOT NULL REFERENCES students (id),
    action              VARCHAR(20) NOT NULL,
    resulting_section_id BIGINT     REFERENCES sections (id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_promotion_batch_items UNIQUE (promotion_batch_id, student_id),
    CONSTRAINT ck_promotion_items_action CHECK (action IN ('PROMOTED', 'RETAINED', 'SKIPPED'))
);

CREATE TABLE attendance_settings (
    id                        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    academic_year_id          BIGINT      NOT NULL UNIQUE REFERENCES academic_years (id) ON DELETE CASCADE,
    late_tolerance_minutes    INTEGER     NOT NULL DEFAULT 15,
    edit_window_minutes       INTEGER     NOT NULL DEFAULT 60,
    post_window_edit_limit    INTEGER     NOT NULL DEFAULT 1,
    allow_backdated_sessions  BOOLEAN     NOT NULL DEFAULT FALSE,
    backdate_limit_days       INTEGER     NOT NULL DEFAULT 0,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by                BIGINT,
    updated_by                BIGINT,
    version                   BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_attendance_settings_window CHECK (edit_window_minutes >= 0),
    CONSTRAINT ck_attendance_settings_limit CHECK (post_window_edit_limit >= 0)
);

CREATE TABLE attendance_sessions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_assignment_id BIGINT      NOT NULL REFERENCES course_assignments (id) ON DELETE CASCADE,
    schedule_slot_id     BIGINT      REFERENCES schedule_slots (id),
    session_date         DATE        NOT NULL,
    start_time           TIME        NOT NULL,
    end_time             TIME        NOT NULL,
    status               VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    taken_by             BIGINT      REFERENCES teachers (id),
    taken_at             TIMESTAMPTZ,
    post_window_edits    INTEGER     NOT NULL DEFAULT 0,
    closed_at            TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by           BIGINT,
    updated_by           BIGINT,
    version              BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_attendance_sessions UNIQUE (course_assignment_id, session_date, start_time),
    CONSTRAINT ck_attendance_sessions_status CHECK (status IN ('OPEN', 'TAKEN', 'CLOSED'))
);
CREATE INDEX idx_attendance_sessions_date ON attendance_sessions (session_date);

CREATE TABLE attendance_records (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attendance_session_id BIGINT      NOT NULL REFERENCES attendance_sessions (id) ON DELETE CASCADE,
    student_id            BIGINT      NOT NULL REFERENCES students (id),
    status                VARCHAR(20) NOT NULL,
    remarks               VARCHAR(255),
    minutes_late          INTEGER,
    marked_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_by            BIGINT,
    version               BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_attendance_records UNIQUE (attendance_session_id, student_id),
    CONSTRAINT ck_attendance_records_status CHECK (status IN ('PRESENT', 'LATE', 'ABSENT', 'JUSTIFIED'))
);
CREATE INDEX idx_attendance_records_student ON attendance_records (student_id);

CREATE TABLE attendance_session_edits (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attendance_session_id BIGINT      NOT NULL REFERENCES attendance_sessions (id) ON DELETE CASCADE,
    edited_by             BIGINT      REFERENCES users (id),
    within_window         BOOLEAN     NOT NULL,
    changed_records       INTEGER     NOT NULL DEFAULT 0,
    reason                VARCHAR(255),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_attendance_edits_session ON attendance_session_edits (attendance_session_id);

CREATE TABLE assignments (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_assignment_id BIGINT       NOT NULL REFERENCES course_assignments (id) ON DELETE CASCADE,
    academic_period_id   BIGINT       REFERENCES academic_periods (id),
    title                VARCHAR(160) NOT NULL,
    description          TEXT,
    type                 VARCHAR(20)  NOT NULL DEFAULT 'FILE_UPLOAD',
    max_score            NUMERIC(5, 2) NOT NULL DEFAULT 20.00,
    start_date           TIMESTAMPTZ  NOT NULL,
    due_date             TIMESTAMPTZ  NOT NULL,
    allow_late           BOOLEAN      NOT NULL DEFAULT FALSE,
    late_penalty_percent NUMERIC(5, 2) NOT NULL DEFAULT 0,
    status               VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    published_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by           BIGINT,
    updated_by           BIGINT,
    version              BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_assignments_type CHECK (type IN ('FILE_UPLOAD', 'QUIZ', 'LINK', 'MIXED')),
    CONSTRAINT ck_assignments_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    CONSTRAINT ck_assignments_dates CHECK (due_date > start_date),
    CONSTRAINT ck_assignments_score CHECK (max_score > 0)
);
CREATE INDEX idx_assignments_course_assignment ON assignments (course_assignment_id);
CREATE INDEX idx_assignments_due_date ON assignments (due_date);

CREATE TABLE assignment_attachments (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id BIGINT      NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    type          VARCHAR(20) NOT NULL,
    file_id       BIGINT      REFERENCES file_objects (id),
    url           VARCHAR(500),
    label         VARCHAR(160),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_assignment_attachments_type CHECK (type IN ('FILE', 'LINK')),
    CONSTRAINT ck_assignment_attachments_target CHECK (
        (type = 'FILE' AND file_id IS NOT NULL) OR (type = 'LINK' AND url IS NOT NULL)
    )
);

CREATE TABLE quizzes (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id            BIGINT      NOT NULL UNIQUE REFERENCES assignments (id) ON DELETE CASCADE,
    time_limit_minutes       INTEGER,
    attempts_allowed         INTEGER     NOT NULL DEFAULT 1,
    shuffle_questions        BOOLEAN     NOT NULL DEFAULT FALSE,
    shuffle_options          BOOLEAN     NOT NULL DEFAULT FALSE,
    show_results_immediately BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    version                  BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT ck_quizzes_attempts CHECK (attempts_allowed > 0)
);

CREATE TABLE quiz_questions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id    BIGINT        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    ordinal    INTEGER       NOT NULL,
    statement  TEXT          NOT NULL,
    type       VARCHAR(20)   NOT NULL,
    score      NUMERIC(5, 2) NOT NULL DEFAULT 1,
    required   BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version    BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_quiz_questions UNIQUE (quiz_id, ordinal),
    CONSTRAINT ck_quiz_questions_type CHECK (type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE', 'OPEN_TEXT'))
);

CREATE TABLE quiz_options (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_question_id BIGINT      NOT NULL REFERENCES quiz_questions (id) ON DELETE CASCADE,
    ordinal          INTEGER     NOT NULL,
    text             VARCHAR(500) NOT NULL,
    correct          BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_quiz_options UNIQUE (quiz_question_id, ordinal)
);

CREATE TABLE submissions (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id  BIGINT        NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    student_id     BIGINT        NOT NULL REFERENCES students (id),
    status         VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    student_note   VARCHAR(1000),
    submitted_at   TIMESTAMPTZ,
    score          NUMERIC(5, 2),
    feedback       VARCHAR(1000),
    graded_at      TIMESTAMPTZ,
    graded_by      BIGINT        REFERENCES teachers (id),
    late           BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by     BIGINT,
    updated_by     BIGINT,
    version        BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_submissions UNIQUE (assignment_id, student_id),
    CONSTRAINT ck_submissions_status CHECK (status IN ('PENDING', 'SUBMITTED', 'GRADED', 'RETURNED', 'MISSING'))
);
CREATE INDEX idx_submissions_student ON submissions (student_id);
CREATE INDEX idx_submissions_status ON submissions (status);

CREATE TABLE submission_attachments (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id BIGINT      NOT NULL REFERENCES submissions (id) ON DELETE CASCADE,
    type          VARCHAR(20) NOT NULL,
    file_id       BIGINT      REFERENCES file_objects (id),
    url           VARCHAR(500),
    label         VARCHAR(160),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_submission_attachments_type CHECK (type IN ('FILE', 'LINK')),
    CONSTRAINT ck_submission_attachments_target CHECK (
        (type = 'FILE' AND file_id IS NOT NULL) OR (type = 'LINK' AND url IS NOT NULL)
    )
);

CREATE TABLE quiz_attempts (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id        BIGINT        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    submission_id  BIGINT        NOT NULL REFERENCES submissions (id) ON DELETE CASCADE,
    attempt_number INTEGER       NOT NULL DEFAULT 1,
    status         VARCHAR(20)   NOT NULL DEFAULT 'IN_PROGRESS',
    started_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    submitted_at   TIMESTAMPTZ,
    score          NUMERIC(5, 2),
    version        BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_quiz_attempts UNIQUE (submission_id, attempt_number),
    CONSTRAINT ck_quiz_attempts_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'EXPIRED'))
);

CREATE TABLE quiz_answers (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_attempt_id  BIGINT        NOT NULL REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    quiz_question_id BIGINT        NOT NULL REFERENCES quiz_questions (id),
    answer_text      TEXT,
    score_awarded    NUMERIC(5, 2),
    CONSTRAINT uk_quiz_answers UNIQUE (quiz_attempt_id, quiz_question_id)
);

CREATE TABLE quiz_answer_options (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_answer_id BIGINT NOT NULL REFERENCES quiz_answers (id) ON DELETE CASCADE,
    quiz_option_id BIGINT NOT NULL REFERENCES quiz_options (id),
    CONSTRAINT uk_quiz_answer_options UNIQUE (quiz_answer_id, quiz_option_id)
);

CREATE TABLE announcements (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title          VARCHAR(160) NOT NULL,
    content        TEXT         NOT NULL,
    image_file_id  BIGINT       REFERENCES file_objects (id),
    author_id      BIGINT       NOT NULL REFERENCES users (id),
    audience       VARCHAR(20)  NOT NULL DEFAULT 'ALL',
    status         VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    priority       VARCHAR(20)  NOT NULL DEFAULT 'NORMAL',
    pinned         BOOLEAN      NOT NULL DEFAULT FALSE,
    published_at   TIMESTAMPTZ,
    expires_at     TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT,
    updated_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_announcements_audience CHECK (audience IN ('ALL', 'TEACHERS', 'STUDENTS', 'STAFF', 'CUSTOM')),
    CONSTRAINT ck_announcements_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_announcements_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT'))
);
CREATE INDEX idx_announcements_published ON announcements (published_at DESC);
CREATE INDEX idx_announcements_author ON announcements (author_id);

CREATE TABLE announcement_targets (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    announcement_id BIGINT      NOT NULL REFERENCES announcements (id) ON DELETE CASCADE,
    target_type     VARCHAR(30) NOT NULL,
    target_id       BIGINT      NOT NULL,
    CONSTRAINT uk_announcement_targets UNIQUE (announcement_id, target_type, target_id),
    CONSTRAINT ck_announcement_targets_type CHECK (target_type IN ('ROLE', 'GRADE', 'SECTION', 'COURSE_ASSIGNMENT', 'USER'))
);

CREATE TABLE announcement_reads (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    announcement_id BIGINT      NOT NULL REFERENCES announcements (id) ON DELETE CASCADE,
    user_id         BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    read_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_announcement_reads UNIQUE (announcement_id, user_id)
);

CREATE TABLE notifications (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type           VARCHAR(40)  NOT NULL,
    title          VARCHAR(160) NOT NULL,
    message        VARCHAR(500),
    reference_type VARCHAR(40),
    reference_id   BIGINT,
    read_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user ON notifications (user_id, read_at);

CREATE TABLE audit_logs (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      REFERENCES users (id),
    username    VARCHAR(60),
    action      VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60),
    entity_id   BIGINT,
    detail      VARCHAR(1000),
    ip_address  VARCHAR(60),
    user_agent  VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_user ON audit_logs (user_id);
