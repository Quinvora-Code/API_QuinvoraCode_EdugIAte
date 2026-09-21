package com.quinvoracode.iecmcr.storage.repository;

import com.quinvoracode.iecmcr.storage.entity.FileObject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FileObjectRepository extends JpaRepository<FileObject, Long> {

    Optional<FileObject> findByStoredName(String storedName);
}
