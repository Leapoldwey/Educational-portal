package org.example.materialservice.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.*;

import org.example.materialservice.dto.StudentDto;
import org.example.materialservice.dto.TutorDto;
import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.example.materialservice.entity.Material;
import org.example.materialservice.entity.MaterialRecipient;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.mapper.MaterialRecipientMapper;
import org.example.materialservice.repository.MaterialRecipientRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.example.materialservice.service.MaterialParticipantOutboxPublisher;
import org.example.materialservice.service.client.StudentClient;
import org.example.materialservice.service.client.TutorClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class MaterialRecipientServiceImplTest {
    @Mock
    private TutorClient tutorClient;
    @Mock
    private StudentClient studentClient;
    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private MaterialRecipientMapper materialRecipientMapper;
    @Mock
    private MaterialRecipientRepository materialRecipientRepository;
    @Mock
    private MaterialParticipantOutboxPublisher materialParticipantOutboxPublisher;

    @InjectMocks
    private MaterialRecipientServiceImpl service;

    @Test
    void addRecipient_validRequest_savesAndPublishes() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID studentA = UUID.randomUUID();
        UUID studentB = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(tutorId);
        material.setDeleted(false);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(materialRecipientRepository.findAllByMaterial_IdAndRecipientIdIn(eq(materialId), anyList()))
                .thenReturn(List.of());
        when(materialRecipientRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(materialRecipientMapper.toCreatedDto(any())).thenAnswer(inv -> {
            MaterialRecipient mr = inv.getArgument(0);
            return new CreatedMaterialRecipient(
                    UUID.randomUUID(),
                    mr.getId(),
                    mr.getRecipientId(),
                    mr.getAssignedByTutorId(),
                    mr.getAssignedAt(),
                    false
            );
        });
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(materialId, List.of(studentA, studentB));

        //when
        List<CreatedMaterialRecipient> created = service.addRecipient(userId, dto);

        //then
        assertThat(created).hasSize(2);
        verify(materialRecipientRepository).saveAll(anyList());
        verify(materialParticipantOutboxPublisher).participantAdded(eq(material), anyList());
    }

    @Test
    void addRecipient_materialDeleted_throwsException() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        Material material = new Material();
        material.setDeleted(true);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(materialId, List.of(UUID.randomUUID()));

        //when //then
        assertThrows(BusinessException.class, () -> service.addRecipient(userId, dto));
    }

    @Test
    void addRecipient_tutorMismatch_throwsException() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(UUID.randomUUID());
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(UUID.randomUUID(), "name", "url")));
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(materialId, List.of(UUID.randomUUID()));

        //when / then
        assertThrows(BusinessException.class, () -> service.addRecipient(userId, dto));
    }

    @Test
    void addRecipient_duplicateRecipients_returnsEmptyList() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(tutorId);
        material.setDeleted(false);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        MaterialRecipient existing = new MaterialRecipient(UUID.randomUUID(), material, recipient, tutorId, Instant.now(), false);
        when(materialRecipientRepository.findAllByMaterial_IdAndRecipientIdIn(materialId, List.of(recipient)))
                .thenReturn(List.of(existing));
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(materialId, List.of(recipient));

        //when
        List<CreatedMaterialRecipient> result = service.addRecipient(userId, dto);
        //then
        assertThat(result).isEmpty();
    }

    @Test
    void addRecipient_dataIntegrityViolation_throwsException() {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(tutorId);
        material.setDeleted(false);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(materialRecipientRepository.findAllByMaterial_IdAndRecipientIdIn(materialId, List.of(recipient)))
                .thenReturn(List.of());
        when(materialRecipientRepository.saveAll(anyList())).thenThrow(new DataIntegrityViolationException("dup"));
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(materialId, List.of(recipient));

        //when  / then
        assertThrows(BusinessException.class, () -> service.addRecipient(userId, dto));
    }

    @Test
    void removeRecipientById_valid_removesAndPublishes() {
        //given
        UUID userId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setTutorId(tutorId);
        MaterialRecipient mr = new MaterialRecipient(UUID.randomUUID(), material, recipientId, tutorId, Instant.now(), false);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(materialRecipientRepository.findByMaterial_IdAndRecipientId(materialId, recipientId)).thenReturn(Optional.of(mr));

        //when
        service.removeRecipientById(userId, recipientId, materialId);

        //then
        verify(materialParticipantOutboxPublisher).participantRemoved(material, mr);
        verify(materialRecipientRepository).deleteById(mr.getId());
    }

    @Test
    void findById_valid_returnsDto() {
        //given
        UUID userId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        MaterialRecipient mr = new MaterialRecipient(UUID.randomUUID(), new Material(), recipientId, tutorId, Instant.now(), false);
        when(materialRecipientRepository.findById(recipientId)).thenReturn(Optional.of(mr));
        when(tutorClient.findByUserId(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(materialRecipientMapper.toDto(mr))
                .thenReturn(new MaterialRecipientDto(
                        UUID.randomUUID(),
                        mr.getId(),
                        mr.getRecipientId(),
                        mr.getAssignedByTutorId(),
                        mr.getAssignedAt(),
                        false));

        //when
        MaterialRecipientDto dto = service.findById(userId, recipientId);

        //then
        assertThat(dto).isNotNull();
        assertThat(dto.recipientId()).isEqualTo(recipientId);
    }

    @Test
    void markSeen_notSeen_setsSeenAndSaves() {
        //given
        UUID userId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));
        MaterialRecipient mr = new MaterialRecipient(
                UUID.randomUUID(), new Material(), studentId, UUID.randomUUID(), Instant.now(), false);
        when(materialRecipientRepository.findByMaterial_IdAndRecipientId(materialId, studentId)).thenReturn(Optional.of(mr));

        //when
        service.markSeen(userId, materialId);

        //then
        assertThat(mr.isSeen()).isTrue();
        verify(materialRecipientRepository).save(mr);
    }

    @Test
    void markSeen_alreadySeen_doesNotSaveAgain() {
        //given
        UUID userId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));
        MaterialRecipient mr = new MaterialRecipient(
                UUID.randomUUID(), new Material(), studentId, UUID.randomUUID(), Instant.now(), true);
        when(materialRecipientRepository.findByMaterial_IdAndRecipientId(materialId, studentId)).thenReturn(Optional.of(mr));

        //when
        service.markSeen(userId, materialId);

        //then
        verify(materialRecipientRepository, never()).save(any());
    }
}