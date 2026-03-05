package org.example.materialservice.service.impl;


import io.micrometer.core.instrument.Counter;
import org.example.materialservice.dto.TutorDto;
import org.example.materialservice.dto.material.*;
import org.example.materialservice.entity.Attachment;
import org.example.materialservice.entity.Material;
import org.example.materialservice.enums.ActorType;
import org.example.materialservice.enums.AttachmentStatus;
import org.example.materialservice.enums.Visibility;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.exception.ErrorCode;
import org.example.materialservice.mapper.MaterialMapper;
import org.example.materialservice.metrics.DynamicCounters;
import org.example.materialservice.repository.AttachmentRepository;
import org.example.materialservice.repository.MaterialRecipientRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.example.materialservice.service.S3StorageService;
import org.example.materialservice.service.client.StudentClient;
import org.example.materialservice.service.client.TutorClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaterialServiceImplTest {
    @Mock 
    private TutorClient tutorClient;
    @Mock 
    private DynamicCounters counters;
    @Mock 
    private StudentClient studentClient;
    @Mock 
    private MaterialMapper materialMapper;
    @Mock 
    private S3StorageService s3StorageService;
    @Mock 
    private MaterialRepository materialRepository;
    @Mock 
    private AttachmentRepository attachmentRepository;
    @Mock 
    private MaterialRecipientRepository materialRecipientRepository;

    @InjectMocks 
    private MaterialServiceImpl service;
    
    @Test
    void create_valid_createsMaterialAndUpdatesAttachment() {
        //given
        UUID userId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        Attachment attachment = new Attachment();
        attachment.setId(attachmentId);
        attachment.setUploaderId(userId);
        attachment.setStatus(AttachmentStatus.VERIFIED);
        attachment.setStorageKey("s3/key");
        attachment.setContentType("application/pdf");
        attachment.setSize(1024L);
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(materialRepository.existsByS3Key("s3/key")).thenReturn(false);
        CreatingMaterial creating = new CreatingMaterial(
                "title",
                "desc",
                attachmentId,
                "pdf",
                Visibility.PUBLIC.name(),
                Map.of(),
                false);
        Material mapped = new Material();
        when(materialMapper.toEntity(creating)).thenReturn(mapped);
        when(materialRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(materialMapper.toCreatedDto(any())).thenAnswer(inv -> {
            Material m = inv.getArgument(0);
            return new CreatedMaterial(
                    materialId,
                    tutorId,
                    "title",
                    "desc",
                    "key",
                    "pdf",
                    1024L,
                    Visibility.PUBLIC.name(),
                    Map.of(),
                    Instant.now(),
                    null,
                    false,
                    null);
        });
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);

        //when
        CreatedMaterial result = service.create(userId, creating);

        //then
        assertThat(result).isNotNull();
        verify(materialRepository).save(any());
        verify(attachmentRepository).save(attachment);
    }

    @Test
    void create_attachmentIdNull_throws() {
        //given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        CreatingMaterial creating = new CreatingMaterial(
                "title",
                "desc",
                attachmentId,
                "pdf",
                Visibility.PUBLIC.name(),
                Map.of(),
                false);

        //when / then
        assertThrows(BusinessException.class, () -> service.create(userId, creating));
    }

    @Test
    void create_attachmentNotFound_throws() {
        //given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(UUID.randomUUID(), "name", "url")));
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.empty());
        CreatingMaterial creating = new CreatingMaterial(
                "title",
                "desc",
                attachmentId,
                "pdf",
                Visibility.PUBLIC.name(),
                Map.of(),
                false);

        //when / then
        assertThrows(BusinessException.class, () -> service.create(userId, creating));
    }

    @Test
    void updateById_changeAttachment_replacesAndDeletesOld() {
        // given
        UUID userId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        when(tutorClient.findByUserId(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(tutorId);
        material.setS3Key("oldKey");
        when(materialRepository.findById(materialId))
                .thenReturn(Optional.of(material));
        Attachment newAtt = new Attachment();
        newAtt.setId(attachmentId);
        newAtt.setUploaderId(userId);
        newAtt.setStatus(AttachmentStatus.VERIFIED);
        newAtt.setStorageKey("newKey");
        newAtt.setContentType("text/plain");
        newAtt.setSize(555L);
        when(attachmentRepository.findById(attachmentId))
                .thenReturn(Optional.of(newAtt));
        when(materialRepository.existsByS3Key("newKey"))
                .thenReturn(false);
        Attachment attachmentFromRepo = new Attachment();
        when(attachmentRepository.findByStorageKey("newKey"))
                .thenReturn(Optional.of(attachmentFromRepo));
        UpdatingMaterial updating = new UpdatingMaterial(
                "new title",
                "new desc",
                attachmentId,
                "pdf",
                Visibility.PUBLIC.name(),
                Map.of(),
                false
        );
        doNothing().when(materialMapper).updateFromDto(eq(updating), any());
        when(materialRepository.save(any()))
                .thenAnswer(inv -> inv.getArgument(0));
        when(materialMapper.toUpdatedDto(any()))
                .thenReturn(mock(UpdatedMaterial.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);

        // when
        UpdatedMaterial updated = service.updateById(materialId, userId, updating);

        // then
        assertThat(updated).isNotNull();
        verify(attachmentRepository).save(newAtt);
        verify(attachmentRepository).findByStorageKey("newKey");
        verify(materialRepository).save(material);
    }

    @Test
    void findById_public_returnsDto() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setVisibility(Visibility.PUBLIC);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(materialMapper.toDto(material))
                .thenReturn(mock(MaterialDto.class));

        //when
        MaterialDto dto = service.findById(materialId, userId, ActorType.STUDENT, false);

        //then
        assertThat(dto).isNotNull();
    }

    @Test
    void findAll_tutor_returnsPage() {
        //given
        UUID userId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        UUID id1 = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(id1), Pageable.ofSize(10), 1);
        when(materialRepository.findIdsByTutorId(tutorId, Pageable.ofSize(10))).thenReturn(idsPage);
        Material material = new Material();
        material.setId(id1);
        when(materialRepository.findAllByIdIn(idsPage.getContent())).thenReturn(List.of(material));
        when(materialMapper.toDto(material)).thenReturn(mock(MaterialDto.class));

        //when
        Page<MaterialDto> res = service.findAll(userId, ActorType.TUTOR, Pageable.ofSize(10));

        //then
        assertThat(res.getTotalElements()).isEqualTo(1);
    }

    @Test
    void deleteById_deletesMaterialAndAttachmentAndCallsS3Delete() {
        //given
        UUID materialId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(userId);
        Attachment att = new Attachment();
        att.setId(UUID.randomUUID());
        att.setStorageKey("s3/key");
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(attachmentRepository.findByMaterialId(materialId)).thenReturn(Optional.of(att));
        doNothing().when(s3StorageService).deleteFile("s3/key");
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);

        //when
        service.deleteById(materialId, userId, false);

        //then
        verify(materialRepository).save(material);
        verify(attachmentRepository).delete(att);
        verify(s3StorageService).deleteFile("s3/key");
    }

    @Test
    void deleteById_deleteFileThrows_logsAndReturnsWithoutDeletingMaterial() {
        //given
        UUID materialId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(userId);
        Attachment att = new Attachment();
        att.setId(UUID.randomUUID());
        att.setStorageKey("s3/key");
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(attachmentRepository.findByMaterialId(materialId)).thenReturn(Optional.of(att));
        doThrow(new BusinessException(ErrorCode.FILE_TOO_LARGE)).when(s3StorageService).deleteFile("s3/key");

        //when
        service.deleteById(materialId, userId, false);

        //then
        verify(materialRepository).save(material);
        verify(s3StorageService).deleteFile("s3/key");
    }
}