package com.quinvoracode.iecmcr.storage.provider;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.storage", name = "provider", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageProvider implements FileStorageProvider {

    private final Path root;

    public LocalFileStorageProvider(AppProperties appProperties) {
        this.root = Paths.get(appProperties.storage().root()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo crear el directorio de almacenamiento " + root, ex);
        }
        log.info("Archivos almacenados en disco local: {}", root);
    }

    @Override
    public void put(String key, InputStream content, long sizeBytes, String contentType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.STORAGE_FAILURE, "No se pudo almacenar el archivo", ex);
        }
    }

    @Override
    public Resource get(String key) {
        Path path = resolve(key);
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("El archivo ya no se encuentra disponible");
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String key) {
        Path path = resolve(key);
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("No se pudo eliminar el archivo fisico {}", path, ex);
        }
    }

    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new ResourceNotFoundException("El archivo ya no se encuentra disponible");
        }
        return path;
    }
}
