package com.collegeerp.common.storage;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.storage.StorageDtos.PresignDownloadResponse;
import com.collegeerp.common.storage.StorageDtos.PresignUploadRequest;
import com.collegeerp.common.storage.StorageDtos.PresignUploadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/storage")
@Tag(name = "Storage - S3 Pre-Signed URLs", description = "Tenant-scoped PDF and Image Upload/Download")
@SecurityRequirement(name = "bearerAuth")
public class StorageController {

    private final StorageService storageService;

    public StorageController(StorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping("/presign-upload")
    @Operation(summary = "Generate a pre-signed S3 PUT URL for uploading a PDF or image")
    public ApiResponse<PresignUploadResponse> presignUpload(
            @Valid @RequestBody PresignUploadRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(storageService.presignUpload(body), request.getRequestURI());
    }

    @GetMapping("/presign-download")
    @Operation(summary = "Generate a pre-signed S3 GET URL for downloading a tenant-owned file")
    public ApiResponse<PresignDownloadResponse> presignDownload(
            @RequestParam String objectKey,
            HttpServletRequest request) {
        return ApiResponse.ok(storageService.presignDownload(objectKey), request.getRequestURI());
    }
}