package com.latticematrix.matrixestate.util;

import com.latticematrix.matrixestate.model.PresignedUpload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dummy AWS S3 Utility for local development
 * 
 * This utility is used when aws.s3.enabled=false in application-local.yaml
 * It simulates S3 operations by logging them instead of making actual AWS calls,
 * allowing the application to run without AWS credentials.
 * 
 * Usage: Replace the real AwsS3Util in local environment
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "false", matchIfMissing = true)
public class DummyAwsS3Util {

    /**
     * Simulates multipart file upload to S3
     * 
     * In production, this would upload the file to AWS S3 in chunks
     * For development, we just log and return success
     */
    public String s3MultipartUploadFile(MultipartFile file, String bucket, String key) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("☁️  DUMMY S3 SERVICE - MULTIPART UPLOAD");
        log.info("───────────────────────────────────────────────────────────");
        log.info("File Name: {}", file.getOriginalFilename());
        log.info("File Size: {} bytes", file.getSize());
        log.info("Content Type: {}", file.getContentType());
        log.info("Bucket: {}", bucket);
        log.info("S3 Key: {}", key);
        log.info("───────────────────────────────────────────────────────────");
        log.info("Status: ✓ SIMULATED UPLOAD SUCCESSFUL");
        log.info("═══════════════════════════════════════════════════════════");
        
        return "Uploaded Successfully (DUMMY): " + key;
    }

    /**
     * Generates a presigned URL for uploading files to S3
     * 
     * In production, this would create a time-limited URL for direct browser uploads
     * For development, we return a local dummy URL
     */
    public PresignedUpload generatePresignedUrl(String fileType, String bucketName, String key) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("🔗 DUMMY S3 SERVICE - GENERATE PRESIGNED UPLOAD URL");
        log.info("───────────────────────────────────────────────────────────");
        log.info("File Type: {}", fileType);
        log.info("Bucket: {}", bucketName);
        log.info("S3 Key: {}", key);
        log.info("Expiration: 10 minutes (dummy)");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Generated Dummy URL: http://localhost:8080/dummy-presigned-upload/{}", key);
        log.info("═══════════════════════════════════════════════════════════");
        
        return new PresignedUpload(key, "http://localhost:8080/dummy-presigned-upload/" + key);
    }

    /**
     * Generates a presigned URL for downloading files from S3
     * 
     * In production, this would create a time-limited download link
     * For development, we return a local dummy URL
     */
    public String generateDownloadPresignedUrl(String bucketName, String key) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("📥 DUMMY S3 SERVICE - GENERATE PRESIGNED DOWNLOAD URL");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Bucket: {}", bucketName);
        log.info("S3 Key: {}", key);
        log.info("Expiration: 10 minutes (dummy)");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Generated Dummy Download URL: http://localhost:8080/dummy-download/{}", key);
        log.info("═══════════════════════════════════════════════════════════");
        
        return "http://localhost:8080/dummy-download/" + key;
    }

    /**
     * Simulates file deletion from S3
     * 
     * In production, this would delete the file from the bucket
     * For development, we just log the operation
     */
    public void deleteFile(String bucketName, String key) {
        log.info("═══════════════════════════════════════════════════════════");
        log.info("🗑️  DUMMY S3 SERVICE - DELETE FILE");
        log.info("───────────────────────────────────────────────────────────");
        log.info("Bucket: {}", bucketName);
        log.info("S3 Key: {}", key);
        log.info("───────────────────────────────────────────────────────────");
        log.info("Status: ✓ SIMULATED DELETE SUCCESSFUL");
        log.info("═══════════════════════════════════════════════════════════");
    }
}
