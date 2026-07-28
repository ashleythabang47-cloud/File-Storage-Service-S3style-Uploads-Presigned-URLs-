package com.example.filestorage.controller;

import com.example.filestorage.dto.FileInfoResponse;
import com.example.filestorage.dto.PresignedUrlResponse;
import com.example.filestorage.dto.UploadResponse;
import com.example.filestorage.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public ResponseEntity<UploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "publicAccess", defaultValue = "false") boolean publicAccess,
            @RequestParam(value = "expiresAt", required = false) Instant expiresAt) {
        return ResponseEntity.ok(fileService.upload(file, description, publicAccess, expiresAt));
    }

    @GetMapping
    public ResponseEntity<List<FileInfoResponse>> listFiles() {
        return ResponseEntity.ok(fileService.listAllFiles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileInfoResponse> getFileInfo(@PathVariable Long id) {
        return ResponseEntity.ok(fileService.getFileInfo(id));
    }

    @GetMapping("/{storageKey}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable String storageKey) {
        Resource resource = fileService.downloadFile(storageKey);
        FileInfoResponse info = fileService.getFileByKey(storageKey);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(info.getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + info.getOriginalName() + "\"")
            .body(resource);
    }

    @GetMapping("/{storageKey}/presigned")
    public ResponseEntity<Resource> downloadWithToken(
            @PathVariable String storageKey,
            @RequestParam String token) {
        Resource resource = fileService.downloadWithToken(storageKey, token);
        FileInfoResponse info = fileService.getFileByKey(storageKey);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(info.getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + info.getOriginalName() + "\"")
            .body(resource);
    }

    @PostMapping("/{storageKey}/presigned")
    public ResponseEntity<PresignedUrlResponse> generatePresignedUrl(@PathVariable String storageKey) {
        return ResponseEntity.ok(fileService.generatePresignedUrl(storageKey));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable Long id) {
        fileService.deleteFile(id);
        return ResponseEntity.noContent().build();
    }
}
