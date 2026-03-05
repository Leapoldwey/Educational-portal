package org.example.materialservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.materialservice.config.S3Properties;
import org.example.materialservice.dto.attachment.PresignedUpload;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.exception.ErrorCode;
import org.example.materialservice.repository.AttachmentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3Service {
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3Properties s3Properties;
    private final AttachmentRepository attachmentRepository;

    @Value("${s3.bucket-name}")
    String bucket;

    public PresignedUpload presignPut(String key, String contentType, Duration ttl) {
        PutObjectRequest por = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest preq = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(por)
                .build();

        PresignedPutObjectRequest p = s3Presigner.presignPutObject(preq);

        return new PresignedUpload(key, p.url().toString(), Instant.now().plus(ttl));
    }

    public HeadObjectResponse headObject(String key) {
        if (key.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_KEY_IS_NULL);
        }

        log.info("headObject bucket={}, key={}", bucket, key);

        HeadObjectRequest r = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        return s3Client.headObject(r);
    }

    public String presignGetUrl(String key, Duration ttl) {
        GetObjectRequest getReq = GetObjectRequest.builder()
                .bucket(s3Properties.getBucketName())
                .key(key)
                .build();

        GetObjectPresignRequest preReq = GetObjectPresignRequest.builder()
                .getObjectRequest(getReq)
                .signatureDuration(ttl)
                .build();

        return s3Presigner.presignGetObject(preReq).url().toString();
    }
}
