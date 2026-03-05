package org.example.materialservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.materialservice.config.S3Properties;
import org.example.materialservice.dto.attachment.*;
import org.example.materialservice.dto.material.DownloadMaterialResult;
import org.example.materialservice.entity.Attachment;
import org.example.materialservice.entity.Material;
import org.example.materialservice.enums.ActorType;
import org.example.materialservice.enums.AttachmentStatus;
import org.example.materialservice.enums.Visibility;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.exception.ErrorCode;
import org.example.materialservice.repository.AttachmentRepository;
import org.example.materialservice.repository.MaterialRecipientRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.example.materialservice.service.AttachmentService;
import org.example.materialservice.service.S3Service;
import org.example.materialservice.service.client.StudentClient;
import org.example.materialservice.service.client.TutorClient;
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
    private final TutorClient tutorClient;
    private final S3Properties s3Properties;
    private final StudentClient studentClient;
    private final MaterialRepository materialRepository;
    private final AttachmentRepository attachmentRepository;
    private final MaterialRecipientRepository materialRecipientRepository;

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
    public String openMaterialById(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId));

        Attachment attachment = attachmentRepository.findByMaterialId(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));

        if (material.getVisibility().equals(Visibility.PUBLIC)) {
            return s3Service.presignGetUrl(attachment.getStorageKey(), Duration.ofMinutes(15));
        }

        if (isAdmin) {
            return s3Service.presignGetUrl(attachment.getStorageKey(), Duration.ofMinutes(15));
        }

        checkAuthorities(material, userId, actorType);

        return s3Service.presignGetUrl(attachment.getStorageKey(), Duration.ofMinutes(15));
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadMaterialResult downloadMaterial(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId));

        Attachment attachment = attachmentRepository.findByMaterialId(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));

        if (!material.getVisibility().equals(Visibility.PUBLIC) && !isAdmin) {
            checkAuthorities(material, userId, actorType);
        }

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
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename);


        return new DownloadMaterialResult(responseBody, headers);
    }

    public void checkAuthorities(Material material, UUID userId, ActorType actorType) {
        if (material.isDeleted()) {
            throw new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, material.getId());
        }

        if (actorType.equals(ActorType.TUTOR)) {
            UUID tutorId = tutorClient.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

            if (!material.getTutorId().equals(tutorId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
            }
        } else if (actorType.equals(ActorType.STUDENT)) {
            UUID studentId = studentClient.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND)).id();

            if (!materialRecipientRepository.existsByMaterialIdAndRecipientId(material.getId(), studentId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
            }
        } else {
            throw new BusinessException(ErrorCode.INVALID_ACTOR_TYPE);
        }
    }
}
