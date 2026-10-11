package com.quinvoracode.iecmcr.assistant.service.support;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Protege la cuota del modelo cuando muchos alumnos usan el asistente a la vez: limita los mensajes por
 * minuto de cada usuario y la cantidad de conversaciones abiertas contra el modelo al mismo tiempo.
 * Usa ReentrantLock y Semaphore (no synchronized) para no fijar los hilos virtuales a su portador.
 */
@Component
public class AssistantThrottle {

    private static final long WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();

    private final int maxPerMinute;
    private final Semaphore concurrent;
    private final Cache<Long, Window> windows = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(2))
            .maximumSize(50_000)
            .build();

    public AssistantThrottle(@Value("${app.assistant.max-messages-per-minute:8}") int maxPerMinute,
                             @Value("${app.assistant.max-concurrent-chats:20}") int maxConcurrent) {
        this.maxPerMinute = maxPerMinute;
        this.concurrent = new Semaphore(Math.max(1, maxConcurrent));
    }

    /** Registra el mensaje si el usuario no supero su limite del ultimo minuto. */
    public boolean allowMessage(Long userId) {
        if (maxPerMinute <= 0) {
            return true;
        }
        return windows.get(userId, id -> new Window()).tryAdd(System.currentTimeMillis(), maxPerMinute);
    }

    /** Reserva un lugar para conversar con el modelo; quien lo obtiene debe llamar a {@link #release()}. */
    public boolean tryAcquire() {
        return concurrent.tryAcquire();
    }

    public void release() {
        concurrent.release();
    }

    private static final class Window {

        private final Deque<Long> moments = new ArrayDeque<>();
        private final ReentrantLock lock = new ReentrantLock();

        boolean tryAdd(long now, int limit) {
            lock.lock();
            try {
                while (!moments.isEmpty() && now - moments.peekFirst() >= WINDOW_MILLIS) {
                    moments.pollFirst();
                }
                if (moments.size() >= limit) {
                    return false;
                }
                moments.addLast(now);
                return true;
            } finally {
                lock.unlock();
            }
        }
    }
}
