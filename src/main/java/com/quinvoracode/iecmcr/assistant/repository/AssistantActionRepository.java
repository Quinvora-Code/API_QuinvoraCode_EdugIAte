package com.quinvoracode.iecmcr.assistant.repository;

import com.quinvoracode.iecmcr.assistant.entity.AssistantAction;
import com.quinvoracode.iecmcr.assistant.enums.AssistantActionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface AssistantActionRepository extends JpaRepository<AssistantAction, Long> {

    Optional<AssistantAction> findByIdAndUserId(Long id, Long userId);

    List<AssistantAction> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, AssistantActionStatus status);

    @Modifying
    @Query("UPDATE AssistantAction a SET a.status = 'EXPIRED', a.resolvedAt = :now "
            + "WHERE a.status = 'PENDING' AND a.createdAt < :limite")
    int expirePending(@Param("limite") OffsetDateTime limite, @Param("now") OffsetDateTime now);
}
