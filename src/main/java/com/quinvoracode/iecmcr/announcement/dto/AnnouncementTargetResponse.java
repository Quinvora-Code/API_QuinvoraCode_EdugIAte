package com.quinvoracode.iecmcr.announcement.dto;

import com.quinvoracode.iecmcr.announcement.enums.AnnouncementTargetType;

public record AnnouncementTargetResponse(Long id, AnnouncementTargetType targetType, Long targetId) {
}
