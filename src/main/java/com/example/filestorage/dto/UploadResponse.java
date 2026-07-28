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
public class UploadResponse {
    private Long id;
    private String originalName;
    private String storageKey;
    private String contentType;
    private Long size;
    private String downloadUrl;
    private String presignedUrl;
    private Instant uploadedAt;
}
