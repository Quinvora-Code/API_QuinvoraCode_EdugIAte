package com.quinvoracode.iecmcr.assignment.repository;

import com.quinvoracode.iecmcr.assignment.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    Optional<Quiz> findByAssignmentId(Long assignmentId);

    boolean existsByAssignmentId(Long assignmentId);

    @Query("SELECT q.assignment.id FROM Quiz q WHERE q.assignment.id IN :assignmentIds")
    List<Long> findAssignmentIdsWithQuiz(Collection<Long> assignmentIds);
}
