package com.quinvoracode.iecmcr.submission.service.impl;

import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.entity.Quiz;
import com.quinvoracode.iecmcr.assignment.entity.QuizOption;
import com.quinvoracode.iecmcr.assignment.entity.QuizQuestion;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.enums.QuestionType;
import com.quinvoracode.iecmcr.assignment.service.AssignmentService;
import com.quinvoracode.iecmcr.assignment.service.QuizService;
import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.submission.dto.QuizAnswerRequest;
import com.quinvoracode.iecmcr.submission.dto.QuizAnswerResponse;
import com.quinvoracode.iecmcr.submission.dto.QuizAttemptResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmitQuizAttemptRequest;
import com.quinvoracode.iecmcr.submission.entity.QuizAnswer;
import com.quinvoracode.iecmcr.submission.entity.QuizAnswerOption;
import com.quinvoracode.iecmcr.submission.entity.QuizAttempt;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.AttemptStatus;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.repository.QuizAttemptRepository;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import com.quinvoracode.iecmcr.submission.service.QuizAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuizAttemptServiceImpl implements QuizAttemptService {

    private static final Duration SUBMIT_GRACE = Duration.ofSeconds(60);

    private final QuizAttemptRepository quizAttemptRepository;
    private final SubmissionRepository submissionRepository;
    private final AssignmentService assignmentService;
    private final QuizService quizService;
    private final AuditService auditService;

    @Override
    @Transactional
    public QuizAttemptResponse start(Long assignmentId) {
        Long studentId = SecurityUtils.currentStudentId();
        Assignment assignment = assignmentService.require(assignmentId);
        if (assignment.getType() != AssignmentType.QUIZ) {
            throw new BusinessException("El trabajo no corresponde a un cuestionario");
        }
        // Antes cualquier alumno podia iniciar el cuestionario de otro salon conociendo su id
        assignmentService.assertCanView(assignment);
        if (!assignment.isOpenForSubmission(OffsetDateTime.now())) {
            throw new BusinessException("El cuestionario no esta disponible en este momento");
        }

        Quiz quiz = quizService.requireByAssignment(assignmentId);
        submissionRepository.createPendingIfAbsent(assignmentId, studentId, SecurityUtils.currentUserIdOrNull());
        Submission submission = submissionRepository.findForUpdate(assignmentId, studentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Entrega del trabajo", assignmentId));

        QuizAttempt inProgress = quizAttemptRepository
                .findFirstBySubmissionIdAndStatusOrderByAttemptNumberDesc(submission.getId(), AttemptStatus.IN_PROGRESS)
                .orElse(null);
        if (inProgress != null) {
            if (!isExpired(inProgress, quiz)) {
                return toResponse(inProgress, quiz);
            }
            // El intento vencio sin enviarse: cuenta como usado y se puede iniciar otro si quedan
            inProgress.setStatus(AttemptStatus.EXPIRED);
        }

        long used = quizAttemptRepository.countBySubmissionId(submission.getId());
        if (used >= quiz.getAttemptsAllowed()) {
            throw new BusinessException("Se agotaron los %d intento(s) permitidos".formatted(quiz.getAttemptsAllowed()));
        }

        QuizAttempt attempt = quizAttemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .submission(submission)
                .attemptNumber((int) used + 1)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(OffsetDateTime.now())
                .build());

        auditService.record("QUIZ_ATTEMPT_STARTED", "QuizAttempt", attempt.getId(),
                "Intento %d de %s".formatted(attempt.getAttemptNumber(), assignment.getTitle()));
        return toResponse(attempt, quiz);
    }

    /**
     * Se bloquea la entrega antes de leer el intento, asi un doble envio se procesa una sola vez. Si el
     * tiempo se agoto, el intento queda EXPIRED aunque la peticion responda con error: antes el rollback
     * lo dejaba IN_PROGRESS para siempre y el alumno ya no podia enviar ni iniciar otro intento.
     */
    @Override
    @Transactional(noRollbackFor = QuizTimeExpiredException.class)
    public QuizAttemptResponse submit(Long attemptId, SubmitQuizAttemptRequest request) {
        Long submissionId = quizAttemptRepository.findSubmissionIdById(attemptId)
                .orElseThrow(() -> ResourceNotFoundException.of("Intento de cuestionario", attemptId));
        Submission submission = submissionRepository.lockById(submissionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Intento de cuestionario", attemptId));
        if (!submission.getStudent().getId().equals(SecurityUtils.currentStudentId())) {
            throw new AccessDeniedOperationException("El intento no pertenece al alumno autenticado");
        }
        QuizAttempt attempt = quizAttemptRepository.findById(attemptId)
                .orElseThrow(() -> ResourceNotFoundException.of("Intento de cuestionario", attemptId));
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessException("El intento ya fue enviado");
        }

        Quiz quiz = attempt.getQuiz();
        Map<Long, QuizQuestion> questions = quiz.getQuestions().stream()
                .collect(Collectors.toMap(QuizQuestion::getId, Function.identity()));
        for (QuizAnswerRequest answerRequest : request.answers()) {
            if (!questions.containsKey(answerRequest.questionId())) {
                throw new BusinessException("La pregunta enviada no pertenece a este cuestionario");
            }
        }

        if (isExpired(attempt, quiz)) {
            attempt.setStatus(AttemptStatus.EXPIRED);
            throw new QuizTimeExpiredException();
        }

        attempt.getAnswers().clear();
        BigDecimal obtained = BigDecimal.ZERO;
        boolean requiresManualReview = false;

        for (QuizAnswerRequest answerRequest : request.answers()) {
            QuizQuestion question = questions.get(answerRequest.questionId());

            QuizAnswer answer = QuizAnswer.builder()
                    .attempt(attempt)
                    .question(question)
                    .answerText(answerRequest.answerText())
                    .build();

            if (question.getType() == QuestionType.OPEN_TEXT) {
                requiresManualReview = true;
                answer.setScoreAwarded(null);
            } else {
                Set<Long> selected = new HashSet<>(
                        answerRequest.selectedOptionIds() == null ? List.of() : answerRequest.selectedOptionIds());
                for (QuizOption option : question.getOptions()) {
                    if (selected.contains(option.getId())) {
                        answer.getSelectedOptions().add(QuizAnswerOption.builder()
                                .answer(answer)
                                .option(option)
                                .build());
                    }
                }
                BigDecimal awarded = gradeChoiceQuestion(question, selected);
                answer.setScoreAwarded(awarded);
                obtained = obtained.add(awarded);
            }
            attempt.getAnswers().add(answer);
        }

        attempt.setStatus(AttemptStatus.SUBMITTED);
        attempt.setSubmittedAt(OffsetDateTime.now());
        attempt.setScore(obtained);

        applyToSubmission(attempt, quiz, obtained, requiresManualReview);
        auditService.record("QUIZ_ATTEMPT_SUBMITTED", "QuizAttempt", attemptId,
                "Puntaje obtenido: " + obtained);
        return toResponse(attempt, quiz);
    }

    /** Sin entrega aun (alumno matriculado despues de publicar) no hay intentos: lista vacia, no error. */
    @Override
    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> myAttempts(Long assignmentId) {
        Long studentId = SecurityUtils.currentStudentId();
        return submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)
                .map(submission -> attemptsOfSubmission(submission.getId()))
                .orElse(List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> attemptsOfSubmission(Long submissionId) {
        return quizAttemptRepository.findBySubmissionIdOrderByAttemptNumberAsc(submissionId).stream()
                .map(attempt -> toResponse(attempt, attempt.getQuiz()))
                .toList();
    }

    private BigDecimal gradeChoiceQuestion(QuizQuestion question, Set<Long> selected) {
        Set<Long> correct = question.getOptions().stream()
                .filter(QuizOption::isCorrect)
                .map(QuizOption::getId)
                .collect(Collectors.toSet());
        return correct.equals(selected) ? question.getScore() : BigDecimal.ZERO;
    }

    private void applyToSubmission(QuizAttempt attempt, Quiz quiz, BigDecimal obtained, boolean requiresManualReview) {
        Submission submission = attempt.getSubmission();
        Assignment assignment = submission.getAssignment();
        OffsetDateTime now = OffsetDateTime.now();

        submission.setSubmittedAt(now);
        submission.setLate(now.isAfter(assignment.getDueDate()));

        BigDecimal totalScore = totalScore(quiz);
        BigDecimal best = quizAttemptRepository.findBySubmissionIdOrderByAttemptNumberAsc(submission.getId()).stream()
                .filter(item -> item.getScore() != null)
                .map(QuizAttempt::getScore)
                .max(BigDecimal::compareTo)
                .orElse(obtained);
        best = best.max(obtained);

        if (requiresManualReview) {
            submission.setStatus(SubmissionStatus.SUBMITTED);
            return;
        }
        if (totalScore.signum() > 0) {
            BigDecimal scaled = best.multiply(assignment.getMaxScore())
                    .divide(totalScore, 2, RoundingMode.HALF_UP);
            submission.setScore(scaled);
        }
        submission.setStatus(SubmissionStatus.GRADED);
        submission.setGradedAt(now);
    }

    /** Se tolera un margen corto para que el envio automatico al llegar a cero no se pierda por la red. */
    private boolean isExpired(QuizAttempt attempt, Quiz quiz) {
        if (quiz.getTimeLimitMinutes() == null) {
            return false;
        }
        return OffsetDateTime.now().isAfter(attempt.getStartedAt()
                .plusMinutes(quiz.getTimeLimitMinutes())
                .plus(SUBMIT_GRACE));
    }

    private BigDecimal totalScore(Quiz quiz) {
        return quiz.getQuestions().stream().map(QuizQuestion::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private QuizAttemptResponse toResponse(QuizAttempt attempt, Quiz quiz) {
        boolean requiresManualReview = attempt.getAnswers().stream()
                .anyMatch(answer -> answer.getQuestion().getType() == QuestionType.OPEN_TEXT);

        List<QuizAnswerResponse> answers = attempt.getAnswers().stream()
                .map(answer -> new QuizAnswerResponse(
                        answer.getId(),
                        answer.getQuestion().getId(),
                        answer.getQuestion().getStatement(),
                        answer.getAnswerText(),
                        answer.getSelectedOptions().stream()
                                .map(selected -> selected.getOption().getId())
                                .toList(),
                        answer.getScoreAwarded(),
                        answer.getQuestion().getScore()))
                .toList();

        return new QuizAttemptResponse(
                attempt.getId(),
                quiz.getId(),
                quiz.getAssignment().getId(),
                attempt.getSubmission().getId(),
                attempt.getAttemptNumber(),
                quiz.getAttemptsAllowed(),
                quiz.getTimeLimitMinutes(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                quiz.getTimeLimitMinutes() == null
                        ? null
                        : attempt.getStartedAt().plusMinutes(quiz.getTimeLimitMinutes()),
                attempt.getSubmittedAt(),
                attempt.getScore(),
                totalScore(quiz),
                requiresManualReview,
                answers);
    }

    /** Error de negocio que no revierte la transaccion: el intento debe quedar marcado como vencido. */
    static class QuizTimeExpiredException extends BusinessException {

        QuizTimeExpiredException() {
            super("El tiempo del cuestionario expiro");
        }
    }
}
