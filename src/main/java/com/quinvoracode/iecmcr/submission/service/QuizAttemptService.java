package com.quinvoracode.iecmcr.submission.service;

import com.quinvoracode.iecmcr.submission.dto.QuizAttemptResponse;
import com.quinvoracode.iecmcr.submission.dto.SubmitQuizAttemptRequest;

import java.util.List;

public interface QuizAttemptService {

    QuizAttemptResponse start(Long assignmentId);

    QuizAttemptResponse submit(Long attemptId, SubmitQuizAttemptRequest request);

    List<QuizAttemptResponse> myAttempts(Long assignmentId);

    List<QuizAttemptResponse> attemptsOfSubmission(Long submissionId);
}
