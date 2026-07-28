package com.example.filestorage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileInfoResponse {
    private Long id;
    private String originalName;
    private String storageKey;
    private String contentType;
    private Long size;
    private String sizeReadable;
    private String checksum;
    private String description;
    private boolean publicAccess;
    private Instant uploadedAt;
    private Instant expiresAt;
    private String downloadUrl;
}
