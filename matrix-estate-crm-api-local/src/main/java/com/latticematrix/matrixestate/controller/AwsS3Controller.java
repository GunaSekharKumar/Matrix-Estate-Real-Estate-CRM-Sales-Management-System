package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.model.PresignedUpload;
import com.latticematrix.matrixestate.util.AwsS3Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/s3") // Ensures api.get('/v1/s3/...') works
@RequiredArgsConstructor
@Slf4j
public class AwsS3Controller {

    private final AwsS3Util awsS3Util;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    /**
     * Matches Frontend: getPresignedDownloadUrl(key)
     * URL: GET /api/v1/s3/download?key=...
     */
    @GetMapping("/download")
    public ResponseEntity<String> downloadPresigned(@RequestParam(value = "key", required = false) String key) {

        // 1. Safety Check: Your frontend logic checks for !fileKey,
        // but this is a double-check to prevent 500 errors.
        if (key == null || key.isBlank() || "null".equalsIgnoreCase(key) || "undefined".equalsIgnoreCase(key)) {
            log.warn("Download request received with invalid key: {}", key);
            return ResponseEntity.badRequest().body("Invalid File Key");
        }

        try {
            // 2. Generate the URL
            String url = awsS3Util.generateDownloadPresignedUrl(bucketName, key);
            return ResponseEntity.ok(url);
        } catch (Exception e) {
            log.error("Error generating presigned URL for key: {}", key, e);
            return ResponseEntity.internalServerError().body("Error generating link");
        }
    }

    // =========================================================
    // KEEPING UPLOAD METHODS COMPATIBLE FOR FUTURE USE
    // =========================================================

    @PostMapping("/upload")
    public ResponseEntity<String> uploadMultipart(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fileType") String fileType,
            @RequestParam("companyId") Long companyId
    ) throws Exception {
        String key = companyId + "/assets/images/" + UUID.randomUUID() + getExtension(fileType);
        log.info("Uploading file. Key: {}", key);

        awsS3Util.s3MultipartUploadFile(file, bucketName, key);

        // Return KEY so frontend can save it if you add upload logic later
        return ResponseEntity.ok(key);
    }

    @GetMapping("/presigned-upload")
    public ResponseEntity<PresignedUpload> generatePresigned(
            @RequestParam("fileType") String fileType,
            @RequestParam("companyId") Long companyId
    ) {
        String key = companyId + "/assets/images/" + UUID.randomUUID() + getExtension(fileType);
        PresignedUpload upload = awsS3Util.generatePresignedUrl(fileType, bucketName, key);
        return ResponseEntity.ok(upload);
    }

    private String getExtension(String fileType) {
        if (fileType == null) return "";
        return switch (fileType.toLowerCase()) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> "";
        };
    }
}