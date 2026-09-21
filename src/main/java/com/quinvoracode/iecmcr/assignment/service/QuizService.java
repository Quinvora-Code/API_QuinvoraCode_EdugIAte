package com.quinvoracode.iecmcr.assignment.service;

import com.quinvoracode.iecmcr.assignment.dto.QuizRequest;
import com.quinvoracode.iecmcr.assignment.dto.QuizResponse;
import com.quinvoracode.iecmcr.assignment.entity.Quiz;

public interface QuizService {

    QuizResponse getForTeacher(Long assignmentId);

    QuizResponse getForStudent(Long assignmentId);

    QuizResponse save(Long assignmentId, QuizRequest request);

    void delete(Long assignmentId);

    Quiz requireByAssignment(Long assignmentId);
}
