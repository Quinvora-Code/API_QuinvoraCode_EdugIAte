package com.quinvoracode.iecmcr.storage.provider;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.InputStream;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.storage", name = "provider", havingValue = "r2")
public class R2FileStorageProvider implements FileStorageProvider {

    private final S3Client client;
    private final String bucket;

    public R2FileStorageProvider(S3Client client, AppProperties appProperties) {
        this.client = client;
        this.bucket = appProperties.storage().r2().bucket();
        log.info("Archivos almacenados en Cloudflare R2, bucket {}", bucket);
    }

    @Override
    public void put(String key, InputStream content, long sizeBytes, String contentType) {
        try {
            client.putObject(request -> request.bucket(bucket).key(key).contentType(contentType),
                    RequestBody.fromInputStream(content, sizeBytes));
        } catch (SdkException ex) {
            throw new ApiException(ErrorCode.STORAGE_FAILURE, "No se pudo almacenar el archivo", ex);
        }
    }

    @Override
    public Resource get(String key) {
        try {
            return new InputStreamResource(client.getObject(request -> request.bucket(bucket).key(key)));
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("El archivo ya no se encuentra disponible");
        } catch (SdkException ex) {
            throw new ApiException(ErrorCode.STORAGE_FAILURE, "No se pudo leer el archivo", ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(request -> request.bucket(bucket).key(key));
        } catch (SdkException ex) {
            log.warn("No se pudo eliminar el objeto {} del bucket {}", key, bucket, ex);
        }
    }
}
