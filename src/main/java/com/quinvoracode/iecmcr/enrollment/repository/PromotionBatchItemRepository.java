package com.quinvoracode.iecmcr.enrollment.repository;

import com.quinvoracode.iecmcr.enrollment.entity.PromotionBatchItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromotionBatchItemRepository extends JpaRepository<PromotionBatchItem, Long> {

    List<PromotionBatchItem> findByPromotionBatchId(Long promotionBatchId);
}
