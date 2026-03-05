package org.example.tutorservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.tutorservice.config.S3Properties;
import org.example.tutorservice.dto.attachment.*;
import org.example.tutorservice.dto.credential.DownloadMaterialResult;
import org.example.tutorservice.entity.Attachment;
import org.example.tutorservice.enums.AttachmentStatus;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.repository.AttachmentRepository;
import org.example.tutorservice.service.AttachmentService;
import org.example.tutorservice.service.S3Service;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static io.jsonwebtoken.lang.Strings.clean;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {
    private final S3Client s3Client;
    private final S3Service s3Service;
    private final S3Properties s3Properties;
    private final AttachmentRepository attachmentRepository;

    @Override
    @Transactional
    public AttachmentInitResponse initFile(UUID userId, AttachmentInitRequest request) {
        if (request.size() > s3Properties.getMaxFileSizeBytes()) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, s3Properties.getMaxFileSizeBytes());
        }

        if (!s3Properties.getAllowedContentTypes().contains(request.contentType())) {
            throw new BusinessException(ErrorCode.INCORRECT_CONTENT_TYPE);
        }

        String key = userId + "/" + UUID.randomUUID() + "-" + clean(request.filename());

        PresignedUpload upload = s3Service.presignPut(key, request.contentType(), Duration.ofMinutes(15));

        Attachment attachment = Attachment.builder()
                .id(UUID.randomUUID())
                .uploaderId(userId)
                .storageKey(key)
                .filename(request.filename())
                .contentType(request.contentType())
                .size(request.size())
                .status(AttachmentStatus.UPLOADING)
                .createdAt(Instant.now())
                .build();

        attachmentRepository.save(attachment);

        return new AttachmentInitResponse(
                attachment.getId(),
                upload.url(),
                upload.expiresAt().toString(),
                attachment.getStorageKey()
        );
    }

    @Override
    @Transactional
    public AttachmentCompleteResponse completeInitFile(UUID userId, AttachmentCompleteRequest request) {
        Attachment attachment = attachmentRepository.findById(request.attachmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND, request.attachmentId()));

        if (!attachment.getUploaderId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        HeadObjectResponse head = s3Service.headObject(attachment.getStorageKey());
        if (request.size() != null && !request.size().equals(head.contentLength())) {
            throw new BusinessException(ErrorCode.ATTACHMENT_SIZE_NOT_MATCH);
        }

        if (head.contentLength() > s3Properties.getMaxFileSizeBytes()) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, s3Properties.getMaxFileSizeBytes());
        }

        if (!s3Properties.getAllowedContentTypes().contains(head.contentType())) {
            throw new BusinessException(ErrorCode.INCORRECT_CONTENT_TYPE);
        }

        attachment.setSize(head.contentLength());
        attachment.setStatus(AttachmentStatus.VERIFIED);
        attachment.setVerifiedAt(Instant.now());

        attachmentRepository.save(attachment);

        return new AttachmentCompleteResponse(attachment.getId(), attachment.getStorageKey());
    }

    @Override
    @Transactional(readOnly = true)
    public String openCredentialById(UUID credentialId) {
        Attachment attachment = attachmentRepository.findByCredentialId(credentialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));

        return s3Service.presignGetUrl(attachment.getStorageKey(), Duration.ofMinutes(15));
    }

    @Override
    public DownloadMaterialResult downloadMaterial(UUID credentialId) {
        Attachment attachment = attachmentRepository.findByCredentialId(credentialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(s3Properties.getBucketName())
                .key(attachment.getStorageKey())
                .build();

        ResponseInputStream<GetObjectResponse> s3is = s3Client.getObject(getObjectRequest);

        StreamingResponseBody responseBody = outputStream -> {
            try (InputStream in = s3is) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
            }
        };

        String filename = attachment.getFilename();
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8)
                .replaceAll("\\+", "%20");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentLength(attachment.getSize());
        headers.setContentType(MediaType.parseMediaType(attachment.getContentType()));
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "credential; filename*=UTF-8''" + encodedFilename);

        return new DownloadMaterialResult(responseBody, headers);
    }
}
