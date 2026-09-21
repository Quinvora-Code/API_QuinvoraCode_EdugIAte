package com.quinvoracode.iecmcr.storage.service;

import com.quinvoracode.iecmcr.storage.dto.StoredFile;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.enums.FileScope;
import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    FileObject storeDocument(MultipartFile file, FileScope scope);

    FileObject storeImage(MultipartFile file, FileScope scope);

    FileObject require(Long fileId);

    StoredFile download(Long fileId);

    void delete(Long fileId);
}
