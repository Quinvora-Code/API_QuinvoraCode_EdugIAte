package com.quinvoracode.iecmcr.assignment.repository;

import com.quinvoracode.iecmcr.assignment.entity.QuizOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizOptionRepository extends JpaRepository<QuizOption, Long> {

    List<QuizOption> findByQuestionIdInOrderByOrdinalAsc(List<Long> questionIds);
}
