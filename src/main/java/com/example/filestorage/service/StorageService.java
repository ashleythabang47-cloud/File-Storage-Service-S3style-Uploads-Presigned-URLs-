package com.example.filestorage.service;

import com.example.filestorage.exception.StorageException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class StorageService {

    @Value("${app.storage.upload-dir:./uploads}")
    private String uploadDir;

    private Path rootPath;

    @PostConstruct
    public void init() {
        this.rootPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootPath);
        } catch (IOException e) {
            throw new StorageException("Could not initialize storage directory", e);
        }
    }

    public void store(String storageKey, MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new StorageException("Cannot store empty file");
            }
            Path target = rootPath.resolve(storageKey).normalize();
            if (!target.startsWith(rootPath)) {
                throw new StorageException("Invalid storage key");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Failed to store file", e);
        }
    }

    public Resource loadAsResource(String storageKey) {
        try {
            Path file = rootPath.resolve(storageKey).normalize();
            if (!file.startsWith(rootPath)) {
                throw new StorageException("Invalid storage key");
            }
            if (!Files.exists(file)) {
                throw new StorageException("File not found: " + storageKey);
            }
            InputStream inputStream = Files.newInputStream(file);
            return new InputStreamResource(inputStream);
        } catch (IOException e) {
            throw new StorageException("Failed to load file", e);
        }
    }

    public long getSize(String storageKey) {
        try {
            Path file = rootPath.resolve(storageKey).normalize();
            return Files.size(file);
        } catch (IOException e) {
            throw new StorageException("Failed to get file size", e);
        }
    }

    public void delete(String storageKey) {
        try {
            Path file = rootPath.resolve(storageKey).normalize();
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new StorageException("Failed to delete file", e);
        }
    }

    public String computeChecksum(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream is = file.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new StorageException("Failed to compute checksum", e);
        }
    }
}
