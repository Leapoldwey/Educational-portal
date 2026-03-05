package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.tutorservice.dto.credential.CreatedTutorCredential;
import org.example.tutorservice.dto.credential.CreatingTutorCredential;
import org.example.tutorservice.dto.credential.TutorCredentialDto;
import org.example.tutorservice.dto.credential.UpdatingTutorCredential;
import org.example.tutorservice.entity.*;
import org.example.tutorservice.enums.AttachmentStatus;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.mapper.TutorCredentialMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorCredentialServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private TutorCredentialMapper tutorCredentialMapper;
    @Mock
    private TutorProfileRepository tutorProfileRepository;
    @Mock
    private TutorCredentialRepository tutorCredentialRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private TutorCredentialServiceImpl service;

    private UUID userId;
    private UUID tutorId;
    private UUID credentialId;
    private UUID attachmentId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        attachmentId = UUID.randomUUID();
    }

    @Test
    void create_shouldCreateCredentialSuccessfully() {
        // given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setUserId(userId);
        Attachment attachment = new Attachment();
        attachment.setId(attachmentId);
        attachment.setUploaderId(userId);
        attachment.setStatus(AttachmentStatus.VERIFIED);
        attachment.setStorageKey("file-key");
        CreatingTutorCredential creatingDto = new CreatingTutorCredential(
                "type",
                attachmentId
        );
        TutorCredential entity = new TutorCredential();
        CreatedTutorCredential createdDto = new CreatedTutorCredential(
                credentialId,
                tutorId,
                "type",
                "url",
                LocalDateTime.now(),
                true
        );
        when(tutorProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(tutorProfile));
        when(attachmentRepository.findById(attachmentId))
                .thenReturn(Optional.of(attachment));
        when(tutorCredentialRepository.existsByFileUrl("file-key"))
                .thenReturn(false);
        when(tutorCredentialMapper.toEntity(creatingDto))
                .thenReturn(entity);
        when(tutorCredentialMapper.toCreatedDto(any()))
                .thenReturn(createdDto);
        when(counters.counter(anyString(), any(Tags.class)))
                .thenReturn(counter);

        // when
        CreatedTutorCredential result = service.create(userId, creatingDto);

        // then
        assertNotNull(result);
        verify(tutorCredentialRepository).save(entity);
        verify(attachmentRepository).save(attachment);
        verify(counter).increment();
    }

    @Test
    void create_shouldThrowException_whenTutorNotFound() {
        // given
        CreatingTutorCredential creatingDto = new CreatingTutorCredential(
                "type",
                attachmentId
        );
        when(tutorProfileRepository.findByUserId(userId))
                .thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class,
                () -> service.create(userId, creatingDto));
    }

    @Test
    void create_shouldThrowException_whenAttachmentNotVerified() {
        // given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setUserId(userId);
        Attachment attachment = new Attachment();
        attachment.setUploaderId(userId);
        attachment.setStatus(AttachmentStatus.UPLOADING);
        CreatingTutorCredential creatingDto = new CreatingTutorCredential(
                "type",
                attachmentId
        );
        when(tutorProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(tutorProfile));
        when(attachmentRepository.findById(attachmentId))
                .thenReturn(Optional.of(attachment));

        // when / then
        assertThrows(BusinessException.class,
                () -> service.create(userId, creatingDto));
    }

    @Test
    void update_shouldUpdateSuccessfully() {
        // given
        UUID credentialId = UUID.randomUUID();
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setUserId(userId);
        TutorCredential credential = new TutorCredential();
        credential.setId(credentialId);
        credential.setTutor(tutorProfile);
        credential.setFileUrl("old-key");
        Attachment newAttachment = new Attachment();
        newAttachment.setUploaderId(userId);
        newAttachment.setStatus(AttachmentStatus.VERIFIED);
        newAttachment.setStorageKey("new-key");
        UpdatingTutorCredential dto =
                new UpdatingTutorCredential(
                        "new type", attachmentId
                );
        when(tutorCredentialRepository.findByIdWithTutor(credentialId))
                .thenReturn(Optional.of(credential));
        when(attachmentRepository.findById(attachmentId))
                .thenReturn(Optional.of(newAttachment));
        when(tutorCredentialRepository.existsByFileUrl("new-key"))
                .thenReturn(false);
        when(counters.counter(anyString(), any(Tags.class)))
                .thenReturn(counter);

        // when
        service.update(userId, false, credentialId, dto);

        // then
        assertEquals("new-key", credential.getFileUrl());
        assertFalse(credential.isVerified());
        verify(tutorCredentialRepository).save(credential);
        verify(counter).increment();
    }

    @Test
    void update_shouldThrowException_whenAccessDenied() {
        // given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setUserId(UUID.randomUUID());
        TutorCredential credential = new TutorCredential();
        credential.setTutor(tutorProfile);
        when(tutorCredentialRepository.findByIdWithTutor(credentialId))
                .thenReturn(Optional.of(credential));

        // when / then
        assertThrows(BusinessException.class, () -> service.update(userId, false, credentialId, null));
    }

    @Test
    void findById_shouldReturnDto() {
        // given
        UUID id = UUID.randomUUID();
        TutorCredential credential = new TutorCredential();
        TutorCredentialDto dto = new TutorCredentialDto(
                credentialId,
                tutorId,
                "type",
                "url",
                LocalDateTime.now(),
                true
        );
        when(tutorCredentialRepository.findByIdWithTutor(id))
                .thenReturn(Optional.of(credential));
        when(tutorCredentialMapper.toDto(credential))
                .thenReturn(dto);

        // when
        TutorCredentialDto result = service.findById(id);

        // then
        assertNotNull(result);
        verify(tutorCredentialMapper).toDto(credential);
    }

    @Test
    void findAllByTutorId_shouldReturnPage() {
        // given
        UUID tutorId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        UUID credentialId = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(credentialId));
        TutorCredential credential = new TutorCredential();
        credential.setId(credentialId);
        when(tutorCredentialRepository.findIdsByTutorId(tutorId, pageable))
                .thenReturn(idsPage);
        when(tutorCredentialRepository.findAllByIdInWithTutor(List.of(credentialId)))
                .thenReturn(List.of(credential));
        when(tutorCredentialMapper.toDto(credential))
                .thenReturn(new TutorCredentialDto(credentialId, tutorId, "type", "url", LocalDateTime.now(), true));

        // when
        Page<TutorCredentialDto> result =
                service.findAllByTutorId(tutorId, pageable);

        // then
        assertEquals(1, result.getContent().size());
    }

    @Test
    void deleteById_shouldDeleteSuccessfully() {
        // given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setUserId(userId);

        TutorCredential credential = new TutorCredential();
        credential.setTutor(tutorProfile);

        when(tutorCredentialRepository.findById(credentialId))
                .thenReturn(Optional.of(credential));
        when(counters.counter(anyString(), any(Tags.class)))
                .thenReturn(counter);

        // when
        service.deleteById(userId, false, credentialId);

        // then
        verify(tutorCredentialRepository).delete(credential);
        verify(counter).increment();
    }
}
