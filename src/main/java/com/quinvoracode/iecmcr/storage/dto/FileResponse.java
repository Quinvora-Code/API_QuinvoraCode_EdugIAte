package com.quinvoracode.iecmcr.storage.dto;

public record FileResponse(
        Long id,
        String originalName,
        String contentType,
        String extension,
        Long sizeBytes,
        String downloadUrl
) {
}
