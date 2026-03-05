package org.example.chatservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.chatservice.config.S3Properties;
import org.example.chatservice.dto.attachment.*;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.enums.AttachmentStatus;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.service.AttachmentService;
import org.example.chatservice.service.S3Service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static io.jsonwebtoken.lang.Strings.clean;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {
    private final S3Service s3Service;
    private final S3Properties s3Properties;
    private final AttachmentRepository attachmentRepository;
    private final ConversationParticipantRepository participantRepository;

    @Override
    @Transactional
    public AttachmentInitResponse initFile(UUID userId, UUID conversationId, AttachmentInitRequest request) {
        if (!participantRepository.existsByConversationIdAndUserId(conversationId, userId)) {
            throw  new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        if (request.size() > s3Properties.getMaxFileSizeBytes()) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, s3Properties.getMaxFileSizeBytes());
        }

        if (!s3Properties.getAllowedContentTypes().contains(request.contentType())) {
            throw new BusinessException(ErrorCode.INCORRECT_CONTENT_TYPE);
        }

        String key = conversationId + "/" + UUID.randomUUID() + "-" + clean(request.filename());

        PresignedUpload upload = s3Service.presignPut(key, request.contentType(), Duration.ofMinutes(15));

        Attachment attachment = Attachment.builder()
                .id(UUID.randomUUID())
                .conversationId(conversationId)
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
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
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

        attachmentRepository.save(attachment);

        return new AttachmentCompleteResponse(attachment.getId(), attachment.getStorageKey());
    }
}
