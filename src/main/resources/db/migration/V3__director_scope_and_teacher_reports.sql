DELETE FROM role_module_permissions
WHERE role_id = (SELECT id FROM roles WHERE code = 'DIRECTOR')
  AND module_id IN (SELECT id FROM app_modules WHERE category IN ('ALUMNO', 'DOCENTE'));

INSERT INTO app_modules (code, name, description, category, frontend_path, icon, display_order, configurable)
VALUES ('TEACHER_REPORTS', 'Reportes', 'Asistencia y rendimiento de sus salones', 'DOCENTE',
        '/docente/reportes', 'bar-chart', 260, TRUE);

INSERT INTO role_module_permissions (role_id, module_id, can_view, can_create, can_update, can_delete)
SELECT r.id, m.id, TRUE, FALSE, FALSE, FALSE
FROM roles r CROSS JOIN app_modules m
WHERE r.code = 'DOCENTE' AND m.code = 'TEACHER_REPORTS';
