package com.quinvoracode.iecmcr.storage.service;

import com.quinvoracode.iecmcr.storage.entity.FileObject;

public interface FileAccessService {

    /** Devuelve el archivo si el usuario actual puede leerlo; si no, lanza una excepcion de acceso. */
    FileObject requireReadable(Long fileId);
}
