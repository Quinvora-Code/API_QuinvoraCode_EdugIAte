package com.quinvoracode.iecmcr.storage.dto;

import com.quinvoracode.iecmcr.storage.enums.FileScope;

/**
 * Archivo ya guardado en el almacenamiento pero todavia no registrado en la base de datos.
 */
public record PendingUpload(
        String originalName,
        String storedName,
        String relativePath,
        String contentType,
        String extension,
        long sizeBytes,
        String checksum,
        FileScope scope
) {
}
