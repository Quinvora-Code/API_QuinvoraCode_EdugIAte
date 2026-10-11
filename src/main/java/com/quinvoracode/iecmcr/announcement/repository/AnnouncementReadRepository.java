package com.quinvoracode.iecmcr.announcement.repository;

import com.quinvoracode.iecmcr.announcement.entity.AnnouncementRead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AnnouncementReadRepository extends JpaRepository<AnnouncementRead, Long> {

    boolean existsByAnnouncementIdAndUserId(Long announcementId, Long userId);

    @Query("SELECT r.announcement.id FROM AnnouncementRead r WHERE r.user.id = :userId AND r.announcement.id IN :announcementIds")
    List<Long> findReadAnnouncementIds(Long userId, Collection<Long> announcementIds);

    /** Idempotente: dos clics seguidos ya no chocan con la restriccion unica. */
    @Modifying
    @Query(value = """
            INSERT INTO announcement_reads (announcement_id, user_id, read_at)
            VALUES (:announcementId, :userId, now())
            ON CONFLICT (announcement_id, user_id) DO NOTHING
            """, nativeQuery = true)
    int markRead(Long announcementId, Long userId);
}
