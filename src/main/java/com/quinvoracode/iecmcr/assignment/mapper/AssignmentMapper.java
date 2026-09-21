package com.quinvoracode.iecmcr.assignment.mapper;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.AssignmentStatsResponse;
import com.quinvoracode.iecmcr.assignment.dto.AttachmentResponse;
import com.quinvoracode.iecmcr.assignment.dto.QuizOptionResponse;
import com.quinvoracode.iecmcr.assignment.dto.QuizQuestionResponse;
import com.quinvoracode.iecmcr.assignment.dto.QuizResponse;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.entity.AssignmentAttachment;
import com.quinvoracode.iecmcr.assignment.entity.Quiz;
import com.quinvoracode.iecmcr.assignment.entity.QuizQuestion;
import com.quinvoracode.iecmcr.storage.mapper.FileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AssignmentMapper {

    private final FileMapper fileMapper;

    public AssignmentResponse toResponse(Assignment assignment, List<AssignmentAttachment> attachments,
                                         boolean hasQuiz, AssignmentStatsResponse stats) {
        CourseAssignment courseAssignment = assignment.getCourseAssignment();
        return new AssignmentResponse(
                assignment.getId(),
                courseAssignment.getId(),
                courseAssignment.getCourse().getId(),
                courseAssignment.getCourse().getName(),
                courseAssignment.getSection().getId(),
                courseAssignment.getSection().getDisplayName(),
                courseAssignment.getSection().getGrade().getName(),
                courseAssignment.getTeacher().getId(),
                courseAssignment.getTeacher().getPerson().getFullName(),
                assignment.getAcademicPeriod() == null ? null : assignment.getAcademicPeriod().getId(),
                assignment.getAcademicPeriod() == null ? null : assignment.getAcademicPeriod().getName(),
                assignment.getTitle(),
                assignment.getDescription(),
                assignment.getType(),
                assignment.getMaxScore(),
                assignment.getStartDate(),
                assignment.getDueDate(),
                assignment.isAllowLate(),
                assignment.getLatePenaltyPercent(),
                assignment.getStatus(),
                assignment.getPublishedAt(),
                assignment.isOpenForSubmission(OffsetDateTime.now()),
                hasQuiz,
                attachments == null ? List.of() : attachments.stream().map(this::toResponse).toList(),
                stats);
    }

    public AttachmentResponse toResponse(AssignmentAttachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getType(),
                attachment.getLabel(),
                attachment.getUrl(),
                fileMapper.toResponse(attachment.getFile()));
    }

    public QuizResponse toResponse(Quiz quiz, boolean includeCorrectAnswers) {
        BigDecimal total = quiz.getQuestions().stream()
                .map(QuizQuestion::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new QuizResponse(
                quiz.getId(),
                quiz.getAssignment().getId(),
                quiz.getTimeLimitMinutes(),
                quiz.getAttemptsAllowed(),
                quiz.isShuffleQuestions(),
                quiz.isShuffleOptions(),
                quiz.isShowResultsImmediately(),
                total,
                quiz.getQuestions().stream()
                        .map(question -> toResponse(question, includeCorrectAnswers))
                        .toList());
    }

    public QuizQuestionResponse toResponse(QuizQuestion question, boolean includeCorrectAnswers) {
        List<QuizOptionResponse> options = question.getOptions().stream()
                .map(option -> new QuizOptionResponse(
                        option.getId(),
                        option.getOrdinal(),
                        option.getText(),
                        includeCorrectAnswers ? option.isCorrect() : null))
                .toList();
        return new QuizQuestionResponse(
                question.getId(),
                question.getOrdinal(),
                question.getStatement(),
                question.getType(),
                question.getScore(),
                question.isRequired(),
                options);
    }
}
