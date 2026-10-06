package com.quinvoracode.iecmcr.storage.provider;

import org.springframework.core.io.Resource;

import java.io.InputStream;

public interface FileStorageProvider {

    void put(String key, InputStream content, long sizeBytes, String contentType);

    Resource get(String key);

    void delete(String key);
}
