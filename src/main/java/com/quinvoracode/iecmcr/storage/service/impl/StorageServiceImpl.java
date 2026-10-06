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
import com.quinvoracode.iecmcr.storage.provider.FileStorageProvider;
import com.quinvoracode.iecmcr.storage.repository.FileObjectRepository;
import com.quinvoracode.iecmcr.storage.service.StorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StorageServiceImpl implements StorageService {

    private final FileObjectRepository fileObjectRepository;
    private final UserRepository userRepository;
    private final FileStorageProvider provider;
    private final AppProperties.Storage properties;

    public StorageServiceImpl(FileObjectRepository fileObjectRepository,
                              UserRepository userRepository,
                              FileStorageProvider provider,
                              AppProperties appProperties) {
        this.fileObjectRepository = fileObjectRepository;
        this.userRepository = userRepository;
        this.provider = provider;
        this.properties = appProperties.storage();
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
        return new StoredFile(provider.get(fileObject.getRelativePath()), fileObject.getOriginalName(),
                fileObject.getContentType(), fileObject.getSizeBytes());
    }

    @Override
    @Transactional
    public void delete(Long fileId) {
        FileObject fileObject = require(fileId);
        String key = fileObject.getRelativePath();
        fileObjectRepository.delete(fileObject);
        afterCommit(() -> provider.delete(key));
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
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();

        String checksum;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = file.getInputStream();
                 DigestInputStream digestStream = new DigestInputStream(input, digest)) {
                provider.put(relativePath, digestStream, file.getSize(), contentType);
            }
            checksum = HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new ApiException(ErrorCode.STORAGE_FAILURE, "No se pudo almacenar el archivo", ex);
        }
        afterRollback(() -> provider.delete(relativePath));

        FileObject fileObject = FileObject.builder()
                .originalName(originalName)
                .storedName(storedName)
                .relativePath(relativePath)
                .contentType(contentType)
                .extension(extension)
                .sizeBytes(file.getSize())
                .checksum(checksum)
                .scope(scope)
                .uploadedBy(resolveUploader())
                .build();
        return fileObjectRepository.save(fileObject);
    }

    private void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private void afterRollback(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    action.run();
                }
            }
        });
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
}
