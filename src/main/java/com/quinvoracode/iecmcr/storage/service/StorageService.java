package com.quinvoracode.iecmcr.storage.service;

import com.quinvoracode.iecmcr.storage.dto.PendingUpload;
import com.quinvoracode.iecmcr.storage.dto.StoredFile;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import com.quinvoracode.iecmcr.storage.enums.FileScope;
import org.springframework.web.multipart.MultipartFile;

/**
 * Las subidas van en dos pasos para no retener una conexion de la base de datos mientras el archivo viaja
 * al almacenamiento: {@link #uploadDocument}/{@link #uploadImage} se llaman fuera de una transaccion y
 * {@link #register} dentro de la transaccion que crea el adjunto.
 */
public interface StorageService {

    /** Valida y guarda un documento en el almacenamiento. No usa la base de datos. */
    PendingUpload uploadDocument(MultipartFile file, FileScope scope);

    /** Valida y guarda una imagen en el almacenamiento. No usa la base de datos. */
    PendingUpload uploadImage(MultipartFile file, FileScope scope);

    /** Registra un archivo ya subido. Si la transaccion se revierte, el objeto se borra del almacenamiento. */
    FileObject register(PendingUpload upload);

    /** Borra del almacenamiento un archivo subido que no llego a registrarse. */
    void discard(PendingUpload upload);

    FileObject require(Long fileId);

    StoredFile download(FileObject file);

    void delete(Long fileId);
}
