package com.quinvoracode.iecmcr.storage.service.impl;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import com.quinvoracode.iecmcr.storage.dto.StoredFile;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.enums.FileScope;
import com.quinvoracode.iecmcr.storage.repository.FileObjectRepository;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class StorageServiceImpl implements StorageService {

    private final FileObjectRepository fileObjectRepository;
    private final UserRepository userRepository;
    private final AppProperties.Storage properties;
    private final Path root;

    public StorageServiceImpl(FileObjectRepository fileObjectRepository,
                              UserRepository userRepository,
                              AppProperties appProperties) {
        this.fileObjectRepository = fileObjectRepository;
        this.userRepository = userRepository;
        this.properties = appProperties.storage();
        this.root = Paths.get(properties.root()).toAbsolutePath().normalize();
        createRootDirectory();
    }

    @Override
    @Transactional
    public FileObject storeDocument(MultipartFile file, FileScope scope) {
        return store(file, scope, properties.allowedExtensions(), properties.maxFileSizeBytes(),
                "El archivo supera el maximo de " + properties.maxFileSizeMb() + " MB");
    }

    @Override
    @Transactional
    public FileObject storeImage(MultipartFile file, FileScope scope) {
        return store(file, scope, properties.allowedImageExtensions(), properties.maxImageSizeBytes(),
                "La imagen supera el maximo de " + properties.maxImageSizeMb() + " MB");
    }

    @Override
    @Transactional(readOnly = true)
    public FileObject require(Long fileId) {
        return fileObjectRepository.findById(fileId)
                .orElseThrow(() -> ResourceNotFoundException.of("Archivo", fileId));
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile download(Long fileId) {
        FileObject fileObject = require(fileId);
        Path path = root.resolve(fileObject.getRelativePath()).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new ResourceNotFoundException("El archivo ya no se encuentra disponible");
        }
        return new StoredFile(new FileSystemResource(path), fileObject.getOriginalName(),
                fileObject.getContentType(), fileObject.getSizeBytes());
    }

    @Override
    @Transactional
    public void delete(Long fileId) {
        FileObject fileObject = require(fileId);
        Path path = root.resolve(fileObject.getRelativePath()).normalize();
        try {
            if (path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            log.warn("No se pudo eliminar el archivo fisico {}", path, ex);
        }
        fileObjectRepository.delete(fileObject);
    }

    private FileObject store(MultipartFile file, FileScope scope, List<String> allowedExtensions,
                             long maxSizeBytes, String sizeMessage) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("El archivo enviado esta vacio");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, sizeMessage);
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "archivo" : file.getOriginalFilename());
        String extension = extensionOf(originalName);
        if (!allowedExtensions.contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED,
                    "El tipo de archivo ." + extension + " no esta permitido");
        }

        LocalDate today = LocalDate.now();
        String folder = "%s/%d/%02d".formatted(scope.name().toLowerCase(Locale.ROOT), today.getYear(), today.getMonthValue());
        String storedName = UUID.randomUUID() + "." + extension;
        String relativePath = folder + "/" + storedName;
        Path target = root.resolve(relativePath).normalize();

        String checksum;
        try {
            Files.createDirectories(target.getParent());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = file.getInputStream();
                 DigestInputStream digestStream = new DigestInputStream(input, digest)) {
                Files.copy(digestStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
            checksum = HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new ApiException(ErrorCode.STORAGE_FAILURE, "No se pudo almacenar el archivo", ex);
        }

        User uploader = resolveUploader();
        FileObject fileObject = FileObject.builder()
                .originalName(originalName)
                .storedName(storedName)
                .relativePath(relativePath)
                .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                .extension(extension)
                .sizeBytes(file.getSize())
                .checksum(checksum)
                .scope(scope)
                .uploadedBy(uploader)
                .build();
        return fileObjectRepository.save(fileObject);
    }

    private User resolveUploader() {
        Long userId = SecurityUtils.currentUserIdOrNull();
        return userId == null ? null : userRepository.getReferenceById(userId);
    }

    private String extensionOf(String filename) {
        int index = filename.lastIndexOf('.');
        if (index < 0 || index == filename.length() - 1) {
            throw new BusinessException("El archivo debe tener una extension valida");
        }
        return filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    private void createRootDirectory() {
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo crear el directorio de almacenamiento " + root, ex);
        }
    }
}
