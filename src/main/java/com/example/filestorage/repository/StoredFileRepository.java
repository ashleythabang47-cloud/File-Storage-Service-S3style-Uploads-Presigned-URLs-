package com.example.filestorage.repository;

import com.example.filestorage.model.StoredFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {
    Optional<StoredFile> findByStorageKey(String storageKey);
    boolean existsByStorageKey(String storageKey);
}
