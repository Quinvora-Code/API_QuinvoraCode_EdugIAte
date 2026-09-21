package com.quinvoracode.iecmcr.dashboard.dto;

public record SectionOccupancyResponse(
        Long sectionId,
        String sectionName,
        String gradeName,
        Integer capacity,
        long enrolled,
        double occupancyRate
) {
}
