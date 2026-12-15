package com.medassist.storage.service;

import com.medassist.common.constants.AppConstants;
import com.medassist.common.exception.FileException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;

/**
 * AWS S3 storage service â€” handles medical report and profile image uploads.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Value("${aws.region}")
    private String region;

    // â”€â”€ Upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    public String uploadReport(String userId, MultipartFile file) {
        validateFile(file, AppConstants.ALLOWED_REPORT_TYPES);
        String key = AppConstants.S3_REPORTS_PREFIX + userId + "/" + generateFileName(file);
        return uploadToS3(file, key, false);
    }

    public String uploadProfileImage(String userId, MultipartFile file) {
        validateFile(file, AppConstants.ALLOWED_IMAGE_TYPES);
        String key = AppConstants.S3_PROFILES_PREFIX + userId + "/profile." +
                     FilenameUtils.getExtension(file.getOriginalFilename());
        return uploadToS3(file, key, true);
    }

    private String uploadToS3(MultipartFile file, String key, boolean publicRead) {
        try {
            PutObjectRequest.Builder builder = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize());

            if (publicRead) {
                builder.acl(ObjectCannedACL.PUBLIC_READ);
            }

            s3Client.putObject(builder.build(),
                    RequestBody.fromBytes(file.getBytes()));

            String url = publicRead
                    ? "https://" + bucketName + ".s3." + region + ".amazonaws.com/" + key
                    : generateSignedUrl(key);

            log.info("Uploaded file to S3: {}", key);
            return url;

        } catch (IOException e) {
            throw new FileException("Failed to upload file: " + e.getMessage(), e);
        } catch (S3Exception e) {
            throw new FileException("S3 upload error: " + e.getMessage(), e);
        }
    }

    // â”€â”€ Signed URL â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    public String generateSignedUrl(String key) {
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(2))
                .getObjectRequest(GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .build())
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    // â”€â”€ Delete â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    public String extractStorageKey(String fileUrlOrKey, String expectedUserId) {
        if (fileUrlOrKey == null || fileUrlOrKey.isBlank()) {
            return null;
        }
        String candidate = fileUrlOrKey.trim();
        int queryIdx = candidate.indexOf('?');
        if (queryIdx >= 0) {
            candidate = candidate.substring(0, queryIdx);
        }
        if (candidate.startsWith("s3://")) {
            int slashAfterBucket = candidate.indexOf('/', 5);
            String uriBucket = slashAfterBucket >= 0 ? candidate.substring(5, slashAfterBucket) : candidate.substring(5);
            if (bucketName != null && !bucketName.isBlank() && !bucketName.equals(uriBucket)) {
                throw new FileException("Storage bucket mismatch");
            }
            candidate = slashAfterBucket >= 0 ? candidate.substring(slashAfterBucket + 1) : "";
        } else if (candidate.startsWith("http://") || candidate.startsWith("https://")) {
            int schemeEnd = candidate.indexOf("://") + 3;
            int pathStart = candidate.indexOf('/', schemeEnd);
            String host = pathStart >= 0 ? candidate.substring(schemeEnd, pathStart) : candidate.substring(schemeEnd);
            String path = pathStart >= 0 ? candidate.substring(pathStart + 1) : "";
            if (bucketName != null && !bucketName.isBlank()
                    && !host.startsWith(bucketName + ".")
                    && !path.startsWith(bucketName + "/")) {
                throw new FileException("Storage bucket mismatch");
            }
            candidate = path.startsWith(bucketName + "/") ? path.substring(bucketName.length() + 1) : path;
        }
        String expectedPrefix = "reports/" + expectedUserId + "/";
        if (!candidate.startsWith(expectedPrefix) || candidate.contains("..")) {
            throw new FileException("Invalid storage key for user report");
        }
        return candidate;
    }

    public void deleteFile(String key) {
        if (key == null || key.isBlank()) {
            throw new FileException("Storage key is missing");
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
        } catch (SdkException e) {
            log.error("Failed to delete file from storage");
            throw new FileException("Failed to delete file from storage", e);
        }
    }

    // â”€â”€ Validation â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private void validateFile(MultipartFile file, String[] allowedTypes) {
        if (file == null || file.isEmpty()) {
            throw new FileException("File is empty or null");
        }
        if (file.getSize() > AppConstants.MAX_FILE_SIZE_BYTES) {
            throw new FileException("File size exceeds the 20MB limit");
        }
        String contentType = file.getContentType();
        boolean allowed = Arrays.asList(allowedTypes).contains(contentType);
        if (!allowed) {
            throw new FileException("File type '" + contentType + "' is not allowed");
        }
    }

    private String generateFileName(MultipartFile file) {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        return UUID.randomUUID() + "." + extension;
    }
}

