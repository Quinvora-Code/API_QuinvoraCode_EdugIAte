package com.quinvoracode.iecmcr.assistant.service.impl;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cursos y salones a cargo de un docente, en el formato que necesita el asistente.
 */
@Service
@RequiredArgsConstructor
public class AssistantCoursesReader {

    private final CourseAssignmentRepository courseAssignmentRepository;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> deDocente(Long teacherId) {
        List<Map<String, Object>> cursos = new ArrayList<>();
        for (CourseAssignment asignacion : courseAssignmentRepository.findByTeacherIdAndActiveTrue(teacherId)) {
            cursos.add(Map.of(
                    "curso_asignacion_id", asignacion.getId(),
                    "curso", asignacion.getCourse().getName(),
                    "salon", asignacion.getSection().getGrade().getName() + " " + asignacion.getSection().getName()));
        }
        return cursos;
    }
}
