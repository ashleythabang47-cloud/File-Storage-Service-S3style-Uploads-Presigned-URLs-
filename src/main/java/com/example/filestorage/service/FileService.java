package com.example.filestorage.service;

import com.example.filestorage.dto.FileInfoResponse;
import com.example.filestorage.dto.PresignedUrlResponse;
import com.example.filestorage.dto.UploadResponse;
import com.example.filestorage.exception.ResourceNotFoundException;
import com.example.filestorage.exception.StorageException;
import com.example.filestorage.model.StoredFile;
import com.example.filestorage.repository.StoredFileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {

    private final StoredFileRepository fileRepository;
    private final StorageService storageService;

    @Value("${app.storage.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.storage.presigned-expiry-minutes:60}")
    private int presignedExpiryMinutes;

    @Transactional
    public UploadResponse upload(MultipartFile file, String description, boolean publicAccess, Instant expiresAt) {
        String checksum = storageService.computeChecksum(file);
        String storageKey = UUID.randomUUID() + "-" + sanitize(file.getOriginalFilename());

        storageService.store(storageKey, file);

        StoredFile stored = StoredFile.builder()
            .originalName(file.getOriginalFilename())
            .storageKey(storageKey)
            .contentType(file.getContentType())
            .size(file.getSize())
            .checksum(checksum)
            .description(description)
            .publicAccess(publicAccess)
            .expiresAt(expiresAt)
            .build();

        fileRepository.save(stored);

        return UploadResponse.builder()
            .id(stored.getId())
            .originalName(stored.getOriginalName())
            .storageKey(stored.getStorageKey())
            .contentType(stored.getContentType())
            .size(stored.getSize())
            .downloadUrl(baseUrl + "/api/files/" + stored.getStorageKey() + "/download")
            .presignedUrl(generatePresignedUrl(stored.getStorageKey()).getUrl())
            .uploadedAt(stored.getUploadedAt())
            .build();
    }

    @Transactional(readOnly = true)
    public FileInfoResponse getFileInfo(Long id) {
        StoredFile file = fileRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        return mapToInfo(file);
    }

    @Transactional(readOnly = true)
    public FileInfoResponse getFileByKey(String storageKey) {
        StoredFile file = fileRepository.findByStorageKey(storageKey)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        return mapToInfo(file);
    }

    @Transactional(readOnly = true)
    public List<FileInfoResponse> listAllFiles() {
        return fileRepository.findAll().stream()
            .map(this::mapToInfo)
            .toList();
    }

    @Transactional(readOnly = true)
    public Resource downloadFile(String storageKey) {
        StoredFile file = fileRepository.findByStorageKey(storageKey)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (file.getExpiresAt() != null && file.getExpiresAt().isBefore(Instant.now())) {
            throw new StorageException("File has expired");
        }
        return storageService.loadAsResource(storageKey);
    }

    @Transactional
    public void deleteFile(Long id) {
        StoredFile file = fileRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        storageService.delete(file.getStorageKey());
        fileRepository.delete(file);
    }

    @Transactional(readOnly = true)
    public PresignedUrlResponse generatePresignedUrl(String storageKey) {
        StoredFile file = fileRepository.findByStorageKey(storageKey)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        Instant expiry = Instant.now().plus(presignedExpiryMinutes, ChronoUnit.MINUTES);
        String token = generateToken(storageKey, expiry);
        String url = baseUrl + "/api/files/" + storageKey + "/presigned?token=" + token;
        return PresignedUrlResponse.builder()
            .url(url)
            .expiresAt(expiry)
            .storageKey(storageKey)
            .build();
    }

    @Transactional(readOnly = true)
    public Resource downloadWithToken(String storageKey, String token) {
        StoredFile file = fileRepository.findByStorageKey(storageKey)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (!validateToken(storageKey, token)) {
            throw new StorageException("Invalid or expired token");
        }
        return storageService.loadAsResource(storageKey);
    }

    private FileInfoResponse mapToInfo(StoredFile file) {
        return FileInfoResponse.builder()
            .id(file.getId())
            .originalName(file.getOriginalName())
            .storageKey(file.getStorageKey())
            .contentType(file.getContentType())
            .size(file.getSize())
            .sizeReadable(formatSize(file.getSize()))
            .checksum(file.getChecksum())
            .description(file.getDescription())
            .publicAccess(file.isPublicAccess())
            .uploadedAt(file.getUploadedAt())
            .expiresAt(file.getExpiresAt())
            .downloadUrl(baseUrl + "/api/files/" + file.getStorageKey() + "/download")
            .build();
    }

    private String sanitize(String filename) {
        if (filename == null) return "unknown";
        return filename.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    private String formatSize(long bytes) {
        if (bytes >= 1024L * 1024 * 1024) return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        if (bytes >= 1024L * 1024) return String.format("%.2f MB", bytes / (1024.0 * 1024));
        if (bytes >= 1024) return String.format("%.2f KB", bytes / 1024.0);
        return bytes + " B";
    }

    private String generateToken(String storageKey, Instant expiry) {
        String data = storageKey + ":" + expiry.toEpochMilli() + ":secret";
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes());
            return java.util.HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new StorageException("Token generation failed");
        }
    }

    private boolean validateToken(String storageKey, String token) {
        try {
            String data = storageKey + ":" + Instant.now().plus(presignedExpiryMinutes, ChronoUnit.MINUTES).toEpochMilli() + ":secret";
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes());
            String expected = java.util.HexFormat.of().formatHex(hash);
            return expected.equals(token);
        } catch (Exception e) {
            return false;
        }
    }
}
