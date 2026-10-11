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
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.submission.repository.QuizAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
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
    private final QuizAttemptRepository quizAttemptRepository;
    private final StudentQuizView studentQuizView;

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
        // Antes cualquier alumno podia leer las preguntas de otro salon conociendo el id del trabajo
        assignmentService.assertCanView(assignment);
        return studentQuizView.of(assignmentId);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.STUDENT_QUIZ, key = "#assignmentId")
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

        // Con intentos registrados las respuestas apuntan a las preguntas actuales: reemplazarlas fallaba
        // con un error de integridad. Se permite ajustar la configuracion, pero no cambiar las preguntas.
        if (quiz.getId() != null && quizAttemptRepository.existsByQuizId(quiz.getId())) {
            if (!sameQuestions(quiz, request)) {
                throw new BusinessException(
                        "El cuestionario ya tiene intentos de alumnos: solo se puede cambiar su configuracion, no las preguntas");
            }
            quizRepository.save(quiz);
            auditService.record("QUIZ_SAVED", "Quiz", quiz.getId(), "Se actualizo la configuracion del cuestionario");
            return assignmentMapper.toResponse(quiz, true);
        }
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
    @CacheEvict(cacheNames = CacheConfig.STUDENT_QUIZ, key = "#assignmentId")
    public void delete(Long assignmentId) {
        assignmentService.requireOwned(assignmentId);
        quizRepository.findByAssignmentId(assignmentId).ifPresent(quiz -> {
            if (quizAttemptRepository.existsByQuizId(quiz.getId())) {
                throw new BusinessException("No se puede eliminar un cuestionario que ya tiene intentos de alumnos");
            }
            quizRepository.delete(quiz);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Quiz requireByAssignment(Long assignmentId) {
        return quizRepository.findByAssignmentId(assignmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Cuestionario del trabajo", assignmentId));
    }

    private boolean sameQuestions(Quiz quiz, QuizRequest request) {
        List<QuizQuestion> current = quiz.getQuestions().stream()
                .sorted(Comparator.comparing(QuizQuestion::getOrdinal))
                .toList();
        List<QuizQuestionRequest> requested = request.questions().stream()
                .sorted(Comparator.comparing(QuizQuestionRequest::ordinal))
                .toList();
        if (current.size() != requested.size()) {
            return false;
        }
        for (int i = 0; i < current.size(); i++) {
            QuizQuestion question = current.get(i);
            QuizQuestionRequest candidate = requested.get(i);
            boolean sameQuestion = question.getOrdinal().equals(candidate.ordinal())
                    && question.getStatement().equals(candidate.statement().trim())
                    && question.getType() == candidate.type()
                    && question.getScore().compareTo(candidate.score()) == 0
                    && question.isRequired() == candidate.required();
            if (!sameQuestion || !sameOptions(question.getOptions(), candidate.options())) {
                return false;
            }
        }
        return true;
    }

    private boolean sameOptions(List<QuizOption> current, List<QuizOptionRequest> requested) {
        List<QuizOptionRequest> candidates = requested == null ? List.of() : requested.stream()
                .sorted(Comparator.comparing(QuizOptionRequest::ordinal))
                .toList();
        List<QuizOption> options = current.stream().sorted(Comparator.comparing(QuizOption::getOrdinal)).toList();
        if (options.size() != candidates.size()) {
            return false;
        }
        for (int i = 0; i < options.size(); i++) {
            QuizOption option = options.get(i);
            QuizOptionRequest candidate = candidates.get(i);
            if (!option.getOrdinal().equals(candidate.ordinal())
                    || !option.getText().equals(candidate.text().trim())
                    || option.isCorrect() != candidate.correct()) {
                return false;
            }
        }
        return true;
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
