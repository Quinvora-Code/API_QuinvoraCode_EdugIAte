package com.quinvoracode.iecmcr.storage.controller;

import com.quinvoracode.iecmcr.storage.dto.StoredFile;
import com.quinvoracode.iecmcr.storage.service.FileAccessService;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@Tag(name = "Archivos")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final StorageService storageService;
    private final FileAccessService fileAccessService;

    @Operation(summary = "Descarga un archivo almacenado")
    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long fileId) {
        fileAccessService.assertCanRead(fileId);
        StoredFile stored = storageService.download(fileId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(stored.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .contentLength(stored.sizeBytes())
                .body(stored.resource());
    }
}
