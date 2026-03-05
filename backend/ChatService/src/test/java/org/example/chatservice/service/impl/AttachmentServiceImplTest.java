package org.example.chatservice.service.impl;

import org.example.chatservice.config.S3Properties;
import org.example.chatservice.dto.attachment.*;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.enums.AttachmentStatus;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.service.S3Service;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceImplTest {
    @Mock
    private S3Service s3Service;
    @Mock
    private S3Properties s3Properties;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private ConversationParticipantRepository participantRepository;

    @InjectMocks
    AttachmentServiceImpl service;

    @Captor
    ArgumentCaptor<Attachment> attachmentCaptor;

    @Test
    void initFile_userNotParticipant_throws() {
        // given
        UUID userId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        AttachmentInitRequest req = mock(AttachmentInitRequest.class);
        when(participantRepository.existsByConversationIdAndUserId(convId, userId)).thenReturn(false);

        // when / then
        assertThrows(BusinessException.class, () -> service.initFile(userId, convId, req));
        verifyNoInteractions(s3Service, attachmentRepository);
    }

    @Test
    void initFile_sizeTooLarge_throws() {
        // given
        UUID userId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        AttachmentInitRequest req = mock(AttachmentInitRequest.class);
        when(participantRepository.existsByConversationIdAndUserId(convId, userId)).thenReturn(true);
        when(req.size()).thenReturn(1_000_000_001L);
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(1_000_000L);

        // when / then
        assertThrows(BusinessException.class, () -> service.initFile(userId, convId, req));
        verifyNoInteractions(s3Service);
    }

    @Test
    void initFile_incorrectContentType_throws() {
        // given
        UUID userId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        AttachmentInitRequest req = mock(AttachmentInitRequest.class);
        when(participantRepository.existsByConversationIdAndUserId(convId, userId)).thenReturn(true);
        when(req.size()).thenReturn(100L);
        when(req.contentType()).thenReturn("application/zip");
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(1_000_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("image/png", "image/jpeg"));

        // when / then
        assertThrows(BusinessException.class, () -> service.initFile(userId, convId, req));
        verifyNoInteractions(s3Service);
    }

    @Test
    void initFile_valid_savesAttachmentAndReturnsResponse() {
        // given
        UUID userId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        AttachmentInitRequest req = mock(AttachmentInitRequest.class);
        when(participantRepository.existsByConversationIdAndUserId(convId, userId)).thenReturn(true);
        when(req.size()).thenReturn(100L);
        when(req.contentType()).thenReturn("image/png");
        when(req.filename()).thenReturn("myfile.png");
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(1_000_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("image/png", "image/jpeg"));
        PresignedUpload upload = new PresignedUpload("https://upload", "url", Instant.now().plusSeconds(60));
        when(s3Service.presignPut(anyString(), eq("image/png"), any(Duration.class))).thenReturn(upload);

        // when
        AttachmentInitResponse resp = service.initFile(userId, convId, req);

        // then
        verify(attachmentRepository).save(attachmentCaptor.capture());
        Attachment saved = attachmentCaptor.getValue();
        assertThat(saved.getConversationId()).isEqualTo(convId);
        assertThat(saved.getUploaderId()).isEqualTo(userId);
        assertThat(saved.getStatus()).isEqualTo(AttachmentStatus.UPLOADING);
        assertThat(resp.uploadUrl()).isEqualTo(upload.url());
        assertThat(resp.storageKey()).isEqualTo(saved.getStorageKey());
    }

    @Test
    void completeInitFile_notFound_throws() {
        // given
        UUID userId = UUID.randomUUID();
        AttachmentCompleteRequest req = mock(AttachmentCompleteRequest.class);
        when(req.attachmentId()).thenReturn(UUID.randomUUID());
        when(attachmentRepository.findById(req.attachmentId())).thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () -> service.completeInitFile(userId, req));
    }

    @Test
    void completeInitFile_sizeMismatch_throws() {
        // given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        AttachmentCompleteRequest req = mock(AttachmentCompleteRequest.class);
        when(req.attachmentId()).thenReturn(attachmentId);

        Attachment attachment = Attachment.builder()
                .id(attachmentId)
                .uploaderId(userId)
                .storageKey("conv/key")
                .size(null)
                .build();
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));

        HeadObjectResponse head = mock(HeadObjectResponse.class);
        when(head.contentLength()).thenReturn(123L);
        when(s3Service.headObject("conv/key")).thenReturn(head);
        when(req.size()).thenReturn(456L);

        // when / then
        assertThrows(BusinessException.class, () -> service.completeInitFile(userId, req));
    }

    @Test
    void completeInitFile_valid_updatesAttachmentAndReturns() {
        // given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        AttachmentCompleteRequest req = mock(AttachmentCompleteRequest.class);
        when(req.attachmentId()).thenReturn(attachmentId);
        when(req.size()).thenReturn(null);
        Attachment attachment = Attachment.builder()
                .id(attachmentId)
                .uploaderId(userId)
                .storageKey("conv/key")
                .filename("f.png")
                .contentType("image/png")
                .status(AttachmentStatus.UPLOADING)
                .build();
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        HeadObjectResponse head = mock(HeadObjectResponse.class);
        when(head.contentLength()).thenReturn(200L);
        when(head.contentType()).thenReturn("image/png");
        when(s3Service.headObject("conv/key")).thenReturn(head);
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(1_000_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("image/png"));

        // when
        AttachmentCompleteResponse resp = service.completeInitFile(userId, req);

        // then
        verify(attachmentRepository).save(attachmentCaptor.capture());
        Attachment saved = attachmentCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(AttachmentStatus.VERIFIED);
        assertThat(saved.getSize()).isEqualTo(200L);
        assertThat(resp.attachmentId()).isEqualTo(attachmentId);
        assertThat(resp.storageKey()).isEqualTo("conv/key");
    }
}