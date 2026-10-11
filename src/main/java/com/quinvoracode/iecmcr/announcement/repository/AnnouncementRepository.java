package com.quinvoracode.iecmcr.announcement.repository;

import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("""
            SELECT a FROM Announcement a
            JOIN FETCH a.author au JOIN FETCH au.person
            LEFT JOIN FETCH a.imageFile
            WHERE a.id = :id
            """)
    Optional<Announcement> findDetailedById(Long id);

    /**
     * Condicion de visibilidad del feed. Los destinatarios se evaluan con EXISTS: antes se unian con LEFT JOIN
     * y hacia falta DISTINCT, lo que multiplicaba filas e impedia usar el indice de publicados.
     */
    String VISIBLE_TO_USER = """
            a.status = 'PUBLISHED'
              AND (a.expiresAt IS NULL OR a.expiresAt > :now)
              AND (a.audience IN :audiences
                   OR EXISTS (SELECT 1 FROM AnnouncementTarget t
                              WHERE t.announcement = a
                                AND ((t.targetType = 'ROLE' AND t.targetId = :roleId)
                                     OR (t.targetType = 'SECTION' AND t.targetId IN :sectionIds)
                                     OR (t.targetType = 'GRADE' AND t.targetId IN :gradeIds)
                                     OR (t.targetType = 'COURSE_ASSIGNMENT' AND t.targetId IN :courseAssignmentIds)
                                     OR (t.targetType = 'USER' AND t.targetId = :userId))))
            """;

    @Query(value = """
            SELECT a FROM Announcement a
            JOIN FETCH a.author au JOIN FETCH au.person
            LEFT JOIN FETCH a.imageFile
            WHERE
            """ + VISIBLE_TO_USER,
            countQuery = "SELECT COUNT(a) FROM Announcement a WHERE " + VISIBLE_TO_USER)
    Page<Announcement> findVisibleFor(Collection<AnnouncementAudience> audiences,
                                      Long roleId,
                                      Collection<Long> sectionIds,
                                      Collection<Long> gradeIds,
                                      Collection<Long> courseAssignmentIds,
                                      Long userId,
                                      OffsetDateTime now,
                                      Pageable pageable);

    /** Igual que el feed pero sin la consulta de conteo: para los paneles que solo muestran los ultimos. */
    @Query("""
            SELECT a FROM Announcement a
            JOIN FETCH a.author au JOIN FETCH au.person
            LEFT JOIN FETCH a.imageFile
            WHERE
            """ + VISIBLE_TO_USER)
    List<Announcement> findLatestVisibleFor(Collection<AnnouncementAudience> audiences,
                                            Long roleId,
                                            Collection<Long> sectionIds,
                                            Collection<Long> gradeIds,
                                            Collection<Long> courseAssignmentIds,
                                            Long userId,
                                            OffsetDateTime now,
                                            Pageable pageable);

    @Query("SELECT COUNT(a) > 0 FROM Announcement a WHERE a.id = :announcementId AND " + VISIBLE_TO_USER)
    boolean isVisibleFor(Long announcementId,
                         Collection<AnnouncementAudience> audiences,
                         Long roleId,
                         Collection<Long> sectionIds,
                         Collection<Long> gradeIds,
                         Collection<Long> courseAssignmentIds,
                         Long userId,
                         OffsetDateTime now);

    @Query("""
            SELECT a FROM Announcement a
            JOIN FETCH a.author au JOIN FETCH au.person
            LEFT JOIN FETCH a.imageFile
            WHERE a.author.id = :authorId
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Announcement> findByAuthor(Long authorId, AnnouncementStatus status, Pageable pageable);

    @Query("""
            SELECT a FROM Announcement a
            JOIN FETCH a.author au JOIN FETCH au.person
            LEFT JOIN FETCH a.imageFile
            WHERE (:status IS NULL OR a.status = :status)
              AND (:audience IS NULL OR a.audience = :audience)
            """)
    Page<Announcement> findAllFiltered(AnnouncementStatus status, AnnouncementAudience audience, Pageable pageable);

    List<Announcement> findTop5ByStatusOrderByPublishedAtDesc(AnnouncementStatus status);

    long countByStatus(AnnouncementStatus status);

    /** Anuncios en borrador cuya hora de publicacion programada ya llego. */
    List<Announcement> findByStatusAndScheduledAtLessThanEqual(AnnouncementStatus status, OffsetDateTime momento);
}
