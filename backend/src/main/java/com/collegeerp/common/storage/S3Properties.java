package com.collegeerp.common.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.s3")
public class S3Properties {

    private String endpoint = "http://localhost:9000";
    private String region = "us-east-1";
    private String bucket = "college-erp-files";
    private String accessKey = "erp_minio_admin";
    private String secretKey = "erp_minio_dev_pass";
    private long presignExpiryMinutes = 15;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public long getPresignExpiryMinutes() {
        return presignExpiryMinutes;
    }

    public void setPresignExpiryMinutes(long presignExpiryMinutes) {
        this.presignExpiryMinutes = presignExpiryMinutes;
    }
}