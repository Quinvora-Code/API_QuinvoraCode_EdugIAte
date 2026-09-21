package com.quinvoracode.iecmcr.storage.mapper;

import com.quinvoracode.iecmcr.storage.dto.FileResponse;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import org.springframework.stereotype.Component;

@Component
public class FileMapper {

    public FileResponse toResponse(FileObject file) {
        if (file == null) {
            return null;
        }
        return new FileResponse(
                file.getId(),
                file.getOriginalName(),
                file.getContentType(),
                file.getExtension(),
                file.getSizeBytes(),
                "/files/" + file.getId() + "/download");
    }
}
