package com.quinvoracode.iecmcr.assignment.service.impl;

import com.quinvoracode.iecmcr.assignment.dto.QuizResponse;
import com.quinvoracode.iecmcr.assignment.mapper.AssignmentMapper;
import com.quinvoracode.iecmcr.assignment.repository.QuizRepository;
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuestionario tal como lo recibe el alumno, sin respuestas correctas. Cuando un salon entero abre el
 * cuestionario a la vez, las preguntas y alternativas se leen una sola vez en lugar de una vez por alumno.
 * Guardar o eliminar el cuestionario limpia esta cache.
 */
@Component
@RequiredArgsConstructor
public class StudentQuizView {

    private final QuizRepository quizRepository;
    private final AssignmentMapper assignmentMapper;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.STUDENT_QUIZ, key = "#assignmentId")
    public QuizResponse of(Long assignmentId) {
        return quizRepository.findByAssignmentId(assignmentId)
                .map(quiz -> assignmentMapper.toResponse(quiz, false))
                .orElseThrow(() -> ResourceNotFoundException.of("Cuestionario del trabajo", assignmentId));
    }
}
