package com.quinvoracode.iecmcr.announcement.service;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementRequest;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AnnouncementService {

    PageResponse<AnnouncementResponse> feed(Pageable pageable);

    List<AnnouncementResponse> latestForCurrentUser(int limit);

    PageResponse<AnnouncementResponse> manage(AnnouncementStatus status, AnnouncementAudience audience,
                                              Pageable pageable);

    PageResponse<AnnouncementResponse> mine(AnnouncementStatus status, Pageable pageable);

    AnnouncementResponse get(Long announcementId);

    AnnouncementResponse create(AnnouncementRequest request);

    AnnouncementResponse update(Long announcementId, AnnouncementRequest request);

    AnnouncementResponse publish(Long announcementId);

    AnnouncementResponse archive(Long announcementId);

    AnnouncementResponse uploadImage(Long announcementId, MultipartFile image);

    void removeImage(Long announcementId);

    void markAsRead(Long announcementId);

    void delete(Long announcementId);
}
