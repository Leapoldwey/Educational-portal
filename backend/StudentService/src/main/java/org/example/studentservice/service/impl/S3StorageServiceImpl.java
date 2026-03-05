package org.example.studentservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.studentservice.aop.Auditable;
import org.example.studentservice.config.S3Properties;
import org.example.studentservice.exception.BusinessException;
import org.example.studentservice.exception.ErrorCode;
import org.example.studentservice.service.S3StorageService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageServiceImpl implements S3StorageService {
    private final S3Client s3Client;
    private final S3Properties properties;

    @Override
    @Auditable(action = "UPLOADED_PHOTO", entityType = "StudentProfile")
    public String uploadPhoto(String folder, MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            return null;
        }

        long size = photo.getSize();
        if (properties.getMaxFileSizeBytes() != null && size > properties.getMaxFileSizeBytes()) {
            throw new BusinessException(ErrorCode.PHOTO_TOO_LARGE);
        }

        String original = StringUtils.cleanPath(
                Objects.requireNonNull(photo.getOriginalFilename(), "original filename is null")
        );

        String ext = StringUtils.getFilenameExtension(original);

        String filename = (ext != null && !ext.isBlank()) ?
                UUID.randomUUID() + "." + ext :
                UUID.randomUUID().toString();

        String datePath = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        String key = String.format("%s/%s/%s", folder, datePath, filename);

        try (InputStream is = photo.getInputStream()) {
            PutObjectRequest por = PutObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .contentType(photo.getContentType())
                    .build();

            s3Client.putObject(por, RequestBody.fromInputStream(is, photo.getSize()));


        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PHOTO_NOT_UPLOADED);
        } catch (S3Exception se) {
            log.error("S3 putObject failed for key={}, bucket={}", key, properties.getBucketName(), se);
            throw new BusinessException(ErrorCode.PHOTO_NOT_UPLOADED, se);
        }

        return key;
    }

    @Override
    @Auditable(action = "DELETED_PHOTO", entityType = "StudentProfile")
    public void deletePhoto(String key) {
        if (key == null || key.isBlank()) {
            return;
        }

        try {
            DeleteObjectRequest dor = DeleteObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .build();
            s3Client.deleteObject(dor);
        } catch (S3Exception se) {
            log.error("S3 deleteObject failed for key={}", key, se);
            throw new BusinessException(ErrorCode.PHOTO_NOT_DELETED, se);
        }
    }
}
