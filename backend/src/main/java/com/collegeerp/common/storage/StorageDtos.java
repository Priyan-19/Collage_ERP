package com.collegeerp.common.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class StorageDtos {

    private StorageDtos() {
    }

    public record PresignUploadRequest(
            @NotBlank(message = "Filename is required") @Size(max = 200) String filename,
            @NotBlank(message = "Content-Type is required") @Size(max = 100) String contentType,
            @Size(max = 50) String folder) {
    }

    public record PresignUploadResponse(
            String objectKey,
            String uploadUrl,
            long expiresInSeconds) {
    }

    public record PresignDownloadResponse(
            String objectKey,
            String downloadUrl,
            long expiresInSeconds) {
    }
}