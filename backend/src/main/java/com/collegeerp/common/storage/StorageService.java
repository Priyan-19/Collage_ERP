package com.collegeerp.common.storage;

import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.storage.StorageDtos.PresignDownloadResponse;
import com.collegeerp.common.storage.StorageDtos.PresignUploadRequest;
import com.collegeerp.common.storage.StorageDtos.PresignUploadResponse;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/webp");

    private static final Set<String> ALLOWED_FOLDERS = Set.of(
            "circulars",
            "calendar",
            "leave-proofs",
            "logos",
            "assignments",
            "general");

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3Properties props;
    private volatile boolean bucketVerified = false;

    public StorageService(S3Client s3Client, S3Presigner s3Presigner, S3Properties props) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.props = props;
    }

    public PresignUploadResponse presignUpload(PresignUploadRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        String contentType = request.contentType().trim().toLowerCase();
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "UNSUPPORTED_FILE_TYPE",
                    "Only PDF, PNG, JPEG, and WebP files are allowed.");
        }

        String folder = (request.folder() == null || request.folder().isBlank())
                ? "general"
                : request.folder().trim().toLowerCase();
        if (!ALLOWED_FOLDERS.contains(folder)) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_FOLDER",
                    "Invalid storage folder: " + folder);
        }

        ensureBucketExists();

        String safeFilename = request.filename().trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        String objectKey = String.format("colleges/%s/%s/%s_%s",
                collegeId, folder, UUID.randomUUID(), safeFilename);

        Duration expiry = Duration.ofMinutes(props.getPresignExpiryMinutes());
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectKey)
                .contentType(contentType)
                .build();

        String uploadUrl = s3Presigner.presignPutObject(
                PutObjectPresignRequest.builder()
                        .signatureDuration(expiry)
                        .putObjectRequest(putRequest)
                        .build())
                .url()
                .toString();

        return new PresignUploadResponse(objectKey, uploadUrl, expiry.toSeconds());
    }

    public PresignDownloadResponse presignDownload(String objectKey) {
        UUID collegeId = TenantContext.requireCollegeId();
        String expectedPrefix = "colleges/" + collegeId + "/";
        if (objectKey == null || !objectKey.startsWith(expectedPrefix)) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "TENANT_STORAGE_ACCESS_DENIED",
                    "Access denied to the requested storage object.");
        }

        Duration expiry = Duration.ofMinutes(props.getPresignExpiryMinutes());
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(props.getBucket())
                .key(objectKey)
                .build();

        String downloadUrl = s3Presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(expiry)
                        .getObjectRequest(getRequest)
                        .build())
                .url()
                .toString();

        return new PresignDownloadResponse(objectKey, downloadUrl, expiry.toSeconds());
    }

    private void ensureBucketExists() {
        if (bucketVerified)
            return;
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(props.getBucket()).build());
            bucketVerified = true;
        } catch (NoSuchBucketException ex) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(props.getBucket()).build());
            bucketVerified = true;
        } catch (Exception ignored) {
            // If offline/mocked during isolated unit tests, presigner still works without
            // network call
        }
    }
}