package com.quinvoracode.iecmcr.announcement.repository;

import com.quinvoracode.iecmcr.announcement.entity.AnnouncementTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementTargetRepository extends JpaRepository<AnnouncementTarget, Long> {

    List<AnnouncementTarget> findByAnnouncementId(Long announcementId);

    void deleteByAnnouncementId(Long announcementId);
}
