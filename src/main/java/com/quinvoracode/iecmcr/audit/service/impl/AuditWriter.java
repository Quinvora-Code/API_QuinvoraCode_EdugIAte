package com.quinvoracode.iecmcr.audit.service.impl;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Escribe la bitacora en lotes. Antes cada accion auditada abria una transaccion nueva (REQUIRES_NEW) y
 * pedia una segunda conexion mientras la peticion retenia la primera: con un pool chico y muchos alumnos a
 * la vez, el pool se agotaba y las peticiones esperaban hasta el timeout. Ahora la peticion solo encola el
 * registro y este componente lo inserta junto con los demas en una sola sentencia.
 */
@Slf4j
@Component
public class AuditWriter {

    private static final String INSERT = """
            INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, detail, ip_address, user_agent, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final int batchSize;
    private final BlockingQueue<AuditEntry> queue;
    private final ReentrantLock flushing = new ReentrantLock();

    public AuditWriter(JdbcTemplate jdbcTemplate,
                       @Value("${app.audit.batch-size:500}") int batchSize,
                       @Value("${app.audit.queue-capacity:50000}") int queueCapacity) {
        this.jdbcTemplate = jdbcTemplate;
        this.batchSize = batchSize;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
    }

    public void enqueue(AuditEntry entry) {
        if (!queue.offer(entry)) {
            log.warn("La cola de auditoria esta llena; se descarta la accion {}", entry.action());
        }
    }

    @Scheduled(fixedDelayString = "${app.audit.flush-interval-ms:1000}")
    public void flush() {
        if (queue.isEmpty() || !flushing.tryLock()) {
            return;
        }
        try {
            List<AuditEntry> batch = new ArrayList<>(Math.min(batchSize, queue.size()));
            while (queue.drainTo(batch, batchSize) > 0) {
                write(batch);
                batch.clear();
            }
        } finally {
            flushing.unlock();
        }
    }

    @PreDestroy
    public void flushOnShutdown() {
        flushing.lock();
        try {
            List<AuditEntry> batch = new ArrayList<>();
            while (queue.drainTo(batch, batchSize) > 0) {
                write(batch);
                batch.clear();
            }
        } finally {
            flushing.unlock();
        }
    }

    private void write(List<AuditEntry> batch) {
        try {
            insert(batch);
        } catch (RuntimeException ex) {
            // Un registro invalido no debe arrastrar al resto del lote: se reintenta uno por uno
            log.warn("Fallo el lote de auditoria ({} registros), se reintenta por separado: {}",
                    batch.size(), ex.getMessage());
            for (AuditEntry entry : batch) {
                try {
                    insert(List.of(entry));
                } catch (RuntimeException single) {
                    log.warn("No se pudo registrar la auditoria de la accion {}: {}", entry.action(), single.getMessage());
                }
            }
        }
    }

    private void insert(List<AuditEntry> entries) {
        jdbcTemplate.batchUpdate(INSERT, entries, entries.size(), (statement, entry) -> {
            if (entry.userId() == null) {
                statement.setNull(1, Types.BIGINT);
            } else {
                statement.setLong(1, entry.userId());
            }
            statement.setString(2, entry.username());
            statement.setString(3, entry.action());
            statement.setString(4, entry.entityType());
            if (entry.entityId() == null) {
                statement.setNull(5, Types.BIGINT);
            } else {
                statement.setLong(5, entry.entityId());
            }
            statement.setString(6, entry.detail());
            statement.setString(7, entry.ipAddress());
            statement.setString(8, entry.userAgent());
            statement.setObject(9, entry.createdAt());
        });
    }

    public record AuditEntry(
            Long userId,
            String username,
            String action,
            String entityType,
            Long entityId,
            String detail,
            String ipAddress,
            String userAgent,
            OffsetDateTime createdAt
    ) {
    }
}
