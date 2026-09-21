package com.quinvoracode.iecmcr.assignment.service.impl;

import com.quinvoracode.iecmcr.assignment.dto.QuizOptionRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizQuestionRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizResponse;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.entity.Quiz;
import com.quinvoracode.iecmcr.assignment.entity.QuizOption;
import com.quinvoracode.iecmcr.assignment.entity.QuizQuestion;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.QuestionType;
import com.quinvoracode.iecmcr.assignment.mapper.AssignmentMapper;
import com.quinvoracode.iecmcr.assignment.repository.QuizRepository;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assignment.service.QuizService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class QuizServiceImpl implements QuizService {

    private final QuizRepository quizRepository;
    private final AssignmentService assignmentService;
    private final AssignmentMapper assignmentMapper;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public QuizResponse getForTeacher(Long assignmentId) {
        assignmentService.requireOwned(assignmentId);
        return assignmentMapper.toResponse(requireByAssignment(assignmentId), true);
    }

    @Override
    @Transactional(readOnly = true)
    public QuizResponse getForStudent(Long assignmentId) {
        Assignment assignment = assignmentService.require(assignmentId);
        if (assignment.getStatus() != AssignmentStatus.PUBLISHED) {
            throw new BusinessException("El cuestionario aun no esta disponible");
        }
        return assignmentMapper.toResponse(requireByAssignment(assignmentId), false);
    }

    @Override
    @Transactional
    public QuizResponse save(Long assignmentId, QuizRequest request) {
        Assignment assignment = assignmentService.requireOwned(assignmentId);
        validate(request);

        Quiz quiz = quizRepository.findByAssignmentId(assignmentId)
                .orElseGet(() -> Quiz.builder().assignment(assignment).build());

        quiz.setTimeLimitMinutes(request.timeLimitMinutes());
        quiz.setAttemptsAllowed(request.attemptsAllowed());
        quiz.setShuffleQuestions(request.shuffleQuestions());
        quiz.setShuffleOptions(request.shuffleOptions());
        quiz.setShowResultsImmediately(request.showResultsImmediately());
        quiz.getQuestions().clear();

        for (QuizQuestionRequest questionRequest : request.questions()) {
            QuizQuestion question = QuizQuestion.builder()
                    .quiz(quiz)
                    .ordinal(questionRequest.ordinal())
                    .statement(questionRequest.statement().trim())
                    .type(questionRequest.type())
                    .score(questionRequest.score())
                    .required(questionRequest.required())
                    .build();

            if (questionRequest.options() != null) {
                for (QuizOptionRequest optionRequest : questionRequest.options()) {
                    question.getOptions().add(QuizOption.builder()
                            .question(question)
                            .ordinal(optionRequest.ordinal())
                            .text(optionRequest.text().trim())
                            .correct(optionRequest.correct())
                            .build());
                }
            }
            quiz.getQuestions().add(question);
        }

        quizRepository.save(quiz);
        auditService.record("QUIZ_SAVED", "Quiz", quiz.getId(),
                "Cuestionario con %d preguntas".formatted(request.questions().size()));
        return assignmentMapper.toResponse(quiz, true);
    }

    @Override
    @Transactional
    public void delete(Long assignmentId) {
        assignmentService.requireOwned(assignmentId);
        quizRepository.findByAssignmentId(assignmentId).ifPresent(quizRepository::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public Quiz requireByAssignment(Long assignmentId) {
        return quizRepository.findByAssignmentId(assignmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Cuestionario del trabajo", assignmentId));
    }

    private void validate(QuizRequest request) {
        Set<Integer> ordinals = new HashSet<>();
        for (QuizQuestionRequest question : request.questions()) {
            if (!ordinals.add(question.ordinal())) {
                throw new BusinessException("El orden " + question.ordinal() + " se repite entre las preguntas");
            }
            List<QuizOptionRequest> options = question.options() == null ? List.of() : question.options();

            if (question.type() == QuestionType.OPEN_TEXT) {
                if (!options.isEmpty()) {
                    throw new BusinessException("Las preguntas abiertas no admiten alternativas");
                }
                continue;
            }
            if (options.size() < 2) {
                throw new BusinessException("La pregunta " + question.ordinal() + " requiere al menos dos alternativas");
            }
            if (question.type() == QuestionType.TRUE_FALSE && options.size() != 2) {
                throw new BusinessException("Las preguntas de verdadero o falso deben tener exactamente dos alternativas");
            }
            long correct = options.stream().filter(QuizOptionRequest::correct).count();
            if (correct == 0) {
                throw new BusinessException("La pregunta " + question.ordinal() + " debe tener una alternativa correcta");
            }
            if (question.type() != QuestionType.MULTIPLE_CHOICE && correct > 1) {
                throw new BusinessException("La pregunta " + question.ordinal() + " admite una sola alternativa correcta");
            }
        }
    }
}
