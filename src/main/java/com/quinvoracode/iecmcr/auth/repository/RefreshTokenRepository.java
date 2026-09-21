package com.quinvoracode.iecmcr.auth.repository;

import com.quinvoracode.iecmcr.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE RefreshToken t SET t.revokedAt = :moment WHERE t.user.id = :userId AND t.revokedAt IS NULL")
    int revokeAllForUser(Long userId, OffsetDateTime moment);

    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.expiresAt < :moment")
    int deleteExpired(OffsetDateTime moment);
}
