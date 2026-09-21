package com.quinvoracode.iecmcr.storage.dto;

import org.springframework.core.io.Resource;

public record StoredFile(Resource resource, String originalName, String contentType, Long sizeBytes) {
}
