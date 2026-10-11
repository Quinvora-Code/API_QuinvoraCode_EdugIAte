package com.quinvoracode.iecmcr.auth.scheduler;

import com.quinvoracode.iecmcr.auth.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Cada inicio de sesion y cada renovacion agregan una fila a refresh_tokens. Sin esta limpieza la tabla
 * crecia sin limite (millones de filas al anio con todo el colegio conectado).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanup {

    private static final int KEEP_REVOKED_DAYS = 2;

    private final RefreshTokenRepository refreshTokenRepository;

    @Scheduled(cron = "${app.maintenance.cron:0 30 3 * * *}")
    @Transactional
    public void purge() {
        OffsetDateTime now = OffsetDateTime.now();
        int deleted = refreshTokenRepository.deleteUnusable(now, now.minusDays(KEEP_REVOKED_DAYS));
        if (deleted > 0) {
            log.info("Se eliminaron {} tokens de refresco vencidos o revocados", deleted);
        }
    }
}
