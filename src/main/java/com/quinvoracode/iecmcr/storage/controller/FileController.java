package com.quinvoracode.iecmcr.storage.controller;

import com.quinvoracode.iecmcr.storage.dto.StoredFile;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.service.FileAccessService;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Tag(name = "Archivos")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofDays(1)).cachePrivate();

    private final StorageService storageService;
    private final FileAccessService fileAccessService;

    /**
     * Los archivos nunca cambian (cada subida tiene un nombre unico), asi que el navegador puede guardarlos:
     * con Cache-Control privado y ETag, abrir de nuevo el mismo PDF ya no lo descarga otra vez del servidor
     * y una revalidacion responde 304 sin leer el objeto del almacenamiento.
     */
    @Operation(summary = "Descarga un archivo almacenado")
    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long fileId, WebRequest request) {
        FileObject file = fileAccessService.requireReadable(fileId);
        String etag = file.getChecksum() == null ? null : "\"" + file.getChecksum() + "\"";
        if (etag != null && request.checkNotModified(etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(CACHE).build();
        }

        StoredFile stored = storageService.download(file);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(stored.originalName(), StandardCharsets.UTF_8)
                .build();
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .contentLength(stored.sizeBytes())
                .cacheControl(CACHE);
        if (etag != null) {
            response.eTag(etag);
        }
        return response.body(stored.resource());
    }
}
