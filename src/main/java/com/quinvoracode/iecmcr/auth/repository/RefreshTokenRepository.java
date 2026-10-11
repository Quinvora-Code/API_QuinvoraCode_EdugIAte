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

    /** Tokens que ya no sirven: vencidos o revocados hace tiempo (los recientes se conservan para detectar reuso). */
    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.expiresAt < :moment OR t.revokedAt < :revokedBefore")
    int deleteUnusable(OffsetDateTime moment, OffsetDateTime revokedBefore);
}
