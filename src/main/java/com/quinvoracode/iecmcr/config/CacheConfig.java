package com.quinvoracode.iecmcr.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Caches en memoria del proceso. Solo guardan DTOs inmutables, nunca entidades JPA, y cada una tiene un
 * tiempo de vida corto para que los datos se refresquen solos aunque falte alguna invalidacion explicita.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /** Principal autenticado por usuario: evita leer usuario, permisos, alumno y docente en cada peticion. */
    public static final String USER_PRINCIPALS = "userPrincipals";

    /** Permisos por modulo de cada rol (solo hay cuatro roles). */
    public static final String MODULE_PERMISSIONS = "modulePermissions";

    /** Menu que se entrega al iniciar sesion, por rol. */
    public static final String ROLE_MENUS = "roleMenus";

    /** Salones, grados y cursos de los que un usuario recibe anuncios. */
    public static final String ANNOUNCEMENT_AUDIENCE = "announcementAudience";

    /** Rendimiento consolidado de los alumnos de un salon (dashboards de alumno, docente y direccion). */
    public static final String SECTION_PERFORMANCE = "sectionPerformance";

    /** Horario semanal de un salon. */
    public static final String SECTION_SCHEDULE = "sectionSchedule";

    /** Trabajos por vencer de un salon (dashboard del alumno). */
    public static final String SECTION_UPCOMING = "sectionUpcoming";

    /** Cuestionario tal como lo ve el alumno (sin respuestas correctas). */
    public static final String STUDENT_QUIZ = "studentQuiz";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.registerCustomCache(USER_PRINCIPALS, build(Duration.ofMinutes(5), 20_000));
        cacheManager.registerCustomCache(MODULE_PERMISSIONS, build(Duration.ofMinutes(10), 50));
        cacheManager.registerCustomCache(ROLE_MENUS, build(Duration.ofMinutes(10), 50));
        cacheManager.registerCustomCache(ANNOUNCEMENT_AUDIENCE, build(Duration.ofMinutes(3), 20_000));
        cacheManager.registerCustomCache(SECTION_PERFORMANCE, build(Duration.ofSeconds(60), 1_000));
        cacheManager.registerCustomCache(SECTION_SCHEDULE, build(Duration.ofMinutes(10), 1_000));
        cacheManager.registerCustomCache(SECTION_UPCOMING, build(Duration.ofSeconds(60), 1_000));
        cacheManager.registerCustomCache(STUDENT_QUIZ, build(Duration.ofMinutes(5), 2_000));
        return cacheManager;
    }

    private static com.github.benmanes.caffeine.cache.Cache<Object, Object> build(Duration ttl, long maxSize) {
        return Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .recordStats()
                .build();
    }
}
