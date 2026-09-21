INSERT INTO roles (code, name, description, system_role) VALUES
    ('DIRECTOR',   'Director',   'Acceso total, gestiona accesos y credenciales', TRUE),
    ('SECRETARIA', 'Secretaria', 'Gestion academica y administrativa',            TRUE),
    ('DOCENTE',    'Docente',    'Gestiona sus cursos, trabajos y asistencias',    TRUE),
    ('ESTUDIANTE', 'Estudiante', 'Consulta su informacion academica',              TRUE);

INSERT INTO app_modules (code, name, description, category, frontend_path, icon, display_order, configurable) VALUES
    ('DASHBOARD',                 'Dashboard',                'Panel principal con indicadores',            'GENERAL',        '/dashboard',                 'dashboard',   10,  FALSE),
    ('PROFILE',                   'Perfil',                   'Datos personales del usuario',               'GENERAL',        '/perfil',                    'user',        20,  FALSE),
    ('NOTIFICATIONS',             'Notificaciones',           'Bandeja de notificaciones',                  'GENERAL',        '/notificaciones',            'bell',        30,  FALSE),

    ('STUDENT_ASSIGNMENTS',       'Mis Trabajos',             'Trabajos asignados y entregas',              'ALUMNO',         '/alumno/trabajos',           'check-square', 110, TRUE),
    ('STUDENT_SCHEDULE',          'Mi Horario',               'Horario de clases del salon',                'ALUMNO',         '/alumno/horario',            'calendar',    120, TRUE),
    ('STUDENT_COURSES',           'Mis Cursos',               'Cursos matriculados',                        'ALUMNO',         '/alumno/cursos',             'book',        130, TRUE),
    ('STUDENT_ANNOUNCEMENTS',     'Mis Anuncios',             'Anuncios dirigidos al alumno',               'ALUMNO',         '/alumno/anuncios',           'megaphone',   140, TRUE),
    ('STUDENT_ATTENDANCE',        'Mis Asistencias',          'Registro de asistencias del alumno',         'ALUMNO',         '/alumno/asistencias',        'clipboard',   150, TRUE),

    ('TEACHER_ASSIGNMENTS',       'Trabajos',                 'Creacion y calificacion de trabajos',        'DOCENTE',        '/docente/trabajos',          'folder',      210, TRUE),
    ('TEACHER_ANNOUNCEMENTS',     'Anuncios',                 'Publicacion de anuncios del docente',        'DOCENTE',        '/docente/anuncios',          'megaphone',   220, TRUE),
    ('TEACHER_ATTENDANCE',        'Asistencia',               'Registro de asistencias por clase',          'DOCENTE',        '/docente/asistencia',        'user-check',  230, TRUE),
    ('TEACHER_SCHEDULE',          'Mi Horario',               'Horario de dictado del docente',             'DOCENTE',        '/docente/horario',           'calendar',    240, TRUE),
    ('TEACHER_COURSES',           'Mis Cursos',               'Cursos y salones a cargo',                   'DOCENTE',        '/docente/cursos',            'book',        250, TRUE),

    ('ADMIN_STUDENTS',            'Alumnos',                  'Registro y edicion de alumnos',              'ADMINISTRACION', '/admin/alumnos',             'users',       310, TRUE),
    ('ADMIN_TEACHERS',            'Docentes',                 'Registro y edicion de docentes',             'ADMINISTRACION', '/admin/docentes',            'users',       320, TRUE),
    ('ADMIN_ENROLLMENTS',         'Matriculas',               'Matricula de alumnos por salon',             'ADMINISTRACION', '/admin/matriculas',          'file-text',   330, TRUE),
    ('ADMIN_PROMOTIONS',          'Promocion de Salones',     'Promocion masiva de alumnos de grado',       'ADMINISTRACION', '/admin/promociones',         'arrow-up',    340, TRUE),
    ('ADMIN_SECTIONS',            'Salones',                  'Grados y secciones por anio academico',      'ADMINISTRACION', '/admin/salones',             'grid',        350, TRUE),
    ('ADMIN_COURSES',             'Cursos',                   'Catalogo de cursos y asignaciones',          'ADMINISTRACION', '/admin/cursos',              'book-open',   360, TRUE),
    ('ADMIN_SCHEDULES',           'Horarios',                 'Configuracion de horarios por salon',        'ADMINISTRACION', '/admin/horarios',            'clock',      370, TRUE),
    ('ADMIN_ANNOUNCEMENTS',       'Anuncios',                 'Anuncios institucionales por audiencia',     'ADMINISTRACION', '/admin/anuncios',            'megaphone',   380, TRUE),
    ('ADMIN_ACADEMIC_YEARS',      'Anios Academicos',         'Anios academicos y periodos',                'ADMINISTRACION', '/admin/anios-academicos',    'calendar',    390, TRUE),
    ('ADMIN_ATTENDANCE_SETTINGS', 'Config. de Asistencias',   'Ventanas y limites de edicion de asistencia','ADMINISTRACION', '/admin/config-asistencias',  'settings',    400, TRUE),
    ('ADMIN_REPORTS',             'Reportes',                 'Reportes academicos consolidados',           'ADMINISTRACION', '/admin/reportes',            'bar-chart',   410, TRUE),

    ('ADMIN_USERS',               'Usuarios y Credenciales',  'Alta, bloqueo y reseteo de credenciales',    'DIRECCION',      '/direccion/usuarios',        'key',         510, FALSE),
    ('ADMIN_ACCESS_CONTROL',      'Control de Accesos',       'Modulos habilitados por rol',                'DIRECCION',      '/direccion/accesos',         'shield',      520, FALSE),
    ('ADMIN_AUDIT',               'Auditoria',                'Bitacora de acciones del sistema',           'DIRECCION',      '/direccion/auditoria',       'list',        530, FALSE);

INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id, m.id, TRUE, TRUE, TRUE, TRUE
FROM roles r CROSS JOIN app_modules m
WHERE r.code = 'DIRECTOR';

INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id, m.id, TRUE, TRUE, TRUE, TRUE
FROM roles r CROSS JOIN app_modules m
WHERE r.code = 'SECRETARIA'
  AND m.category IN ('GENERAL', 'ADMINISTRACION');

INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id, m.id, TRUE, TRUE, TRUE, FALSE
FROM roles r CROSS JOIN app_modules m
WHERE r.code = 'DOCENTE'
  AND m.category IN ('GENERAL', 'DOCENTE');

INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id, m.id, TRUE, FALSE, FALSE, FALSE
FROM roles r CROSS JOIN app_modules m
WHERE r.code = 'ESTUDIANTE'
  AND m.category IN ('GENERAL', 'ALUMNO');

UPDATE role_module_permissions
SET can_create = TRUE, can_update = TRUE
WHERE role_id = (SELECT id FROM roles WHERE code = 'ESTUDIANTE')
  AND module_id = (SELECT id FROM app_modules WHERE code = 'STUDENT_ASSIGNMENTS');

INSERT INTO grades (code, name, level, ordinal) VALUES
    ('S1', '1er Anio', 'SECUNDARIA', 1),
    ('S2', '2do Anio', 'SECUNDARIA', 2),
    ('S3', '3er Anio', 'SECUNDARIA', 3),
    ('S4', '4to Anio', 'SECUNDARIA', 4),
    ('S5', '5to Anio', 'SECUNDARIA', 5);

INSERT INTO courses (code, name, area, description) VALUES
    ('MAT', 'Matematica',                          'Matematica',              'Resolucion de problemas y razonamiento logico'),
    ('COM', 'Comunicacion',                        'Comunicacion',            'Comprension lectora y produccion de textos'),
    ('CYT', 'Ciencia y Tecnologia',                'Ciencias',                'Indagacion cientifica y tecnologia'),
    ('CCS', 'Ciencias Sociales',                   'Ciencias Sociales',       'Historia, geografia y economia'),
    ('DPC', 'Desarrollo Personal y Ciudadania',    'Desarrollo Personal',     'Ciudadania y civica'),
    ('EFI', 'Educacion Fisica',                    'Educacion Fisica',        'Desarrollo psicomotriz y deportivo'),
    ('ART', 'Arte y Cultura',                      'Arte',                    'Expresion artistica y apreciacion cultural'),
    ('ING', 'Ingles',                              'Idiomas',                 'Ingles como lengua extranjera'),
    ('REL', 'Educacion Religiosa',                 'Religion',                'Formacion religiosa'),
    ('EPT', 'Educacion para el Trabajo',           'Trabajo',                 'Competencias laborales y emprendimiento'),
    ('TUT', 'Tutoria',                             'Tutoria',                 'Acompaniamiento socioemocional'),
    ('REF', 'Reforzamiento',                       'Refuerzo',                'Refuerzo academico complementario');
