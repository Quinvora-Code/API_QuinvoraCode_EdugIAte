package com.quinvoracode.iecmcr.enrollment.repository;

import com.quinvoracode.iecmcr.enrollment.entity.PromotionBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PromotionBatchRepository extends JpaRepository<PromotionBatch, Long> {

    Page<PromotionBatch> findAllByOrderByExecutedAtDesc(Pageable pageable);
}
