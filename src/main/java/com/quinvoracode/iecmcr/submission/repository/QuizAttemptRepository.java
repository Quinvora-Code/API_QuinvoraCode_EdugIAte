package com.quinvoracode.iecmcr.submission.repository;

import com.quinvoracode.iecmcr.submission.entity.QuizAttempt;
import com.quinvoracode.iecmcr.submission.enums.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findBySubmissionIdOrderByAttemptNumberAsc(Long submissionId);

    Optional<QuizAttempt> findFirstBySubmissionIdAndStatusOrderByAttemptNumberDesc(Long submissionId, AttemptStatus status);

    long countBySubmissionId(Long submissionId);

    boolean existsByQuizId(Long quizId);

    @Query("SELECT a.submission.id FROM QuizAttempt a WHERE a.id = :attemptId")
    Optional<Long> findSubmissionIdById(Long attemptId);
}
