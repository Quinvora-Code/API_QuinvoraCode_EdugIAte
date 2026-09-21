package com.quinvoracode.iecmcr.announcement.mapper;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementTargetResponse;
import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.storage.mapper.FileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnnouncementMapper {

    private final FileMapper fileMapper;

    public AnnouncementResponse toResponse(Announcement announcement, boolean read) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getContent(),
                fileMapper.toResponse(announcement.getImageFile()),
                announcement.getAuthor().getId(),
                announcement.getAuthor().getPerson().getFullName(),
                announcement.getAuthor().getRole().getCode(),
                announcement.getAudience(),
                announcement.getStatus(),
                announcement.getPriority(),
                announcement.isPinned(),
                announcement.getPublishedAt(),
                announcement.getExpiresAt(),
                read,
                announcement.getTargets().stream()
                        .map(target -> new AnnouncementTargetResponse(
                                target.getId(), target.getTargetType(), target.getTargetId()))
                        .toList());
    }
}
