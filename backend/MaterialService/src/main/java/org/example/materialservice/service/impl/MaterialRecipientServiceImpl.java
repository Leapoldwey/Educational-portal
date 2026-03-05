package org.example.materialservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.materialservice.aop.Auditable;
import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.example.materialservice.entity.Material;
import org.example.materialservice.entity.MaterialRecipient;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.exception.ErrorCode;
import org.example.materialservice.mapper.MaterialRecipientMapper;
import org.example.materialservice.repository.MaterialRecipientRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.example.materialservice.service.MaterialParticipantOutboxPublisher;
import org.example.materialservice.service.MaterialRecipientService;
import org.example.materialservice.service.client.StudentClient;
import org.example.materialservice.service.client.TutorClient;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaterialRecipientServiceImpl implements MaterialRecipientService {
    private final TutorClient tutorClient;
    private final StudentClient studentClient;
    private final MaterialRepository materialRepository;
    private final MaterialRecipientMapper materialRecipientMapper;
    private final MaterialRecipientRepository materialRecipientRepository;
    private final MaterialParticipantOutboxPublisher materialParticipantOutboxPublisher;

    @Override
    @Transactional
    @Auditable(action = "ADDED_RECIPIENTS", entityType = "MaterialRecipient")
    public List<CreatedMaterialRecipient> addRecipient(UUID userId, CreatingMaterialRecipient dto) {
        Material material = materialRepository.findById(dto.materialId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND));

        List<UUID> request = dto.recipientIds().stream()
                .distinct()
                .toList();

        if (material.isDeleted()) {
            throw new BusinessException(ErrorCode.MATERIAL_DELETED);
        }

        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

        if (!material.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        List<MaterialRecipient> existingRecipients = materialRecipientRepository
                .findAllByMaterial_IdAndRecipientIdIn(dto.materialId(), request);

        Set<UUID> existingIds = existingRecipients.stream()
                .map(MaterialRecipient::getRecipientId)
                .collect(Collectors.toSet());

        List<UUID> toAdd = request.stream()
                .filter(id -> !existingIds.contains(id))
                .toList();

        if (toAdd.isEmpty()) {
            return List.of();
        }

        Instant now = Instant.now();
        List<MaterialRecipient> newEntities = toAdd.stream()
                .map(id -> new MaterialRecipient(
                        UUID.randomUUID(),
                        material,
                        id,
                        tutorId,
                        now,
                        false)
                ).toList();

        try {
            materialRecipientRepository.saveAll(newEntities);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.MATERIAL_RECIPIENT_ALREADY_EXISTS);
        }

        materialParticipantOutboxPublisher.participantAdded(material, newEntities);

        return newEntities.stream()
                .map(materialRecipientMapper::toCreatedDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Auditable(action = "REMOVED_RECIPIENT", entityType = "MaterialRecipient")
    public void removeRecipientById(UUID userId, UUID recipientId, UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND));

        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

        if (!material.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        MaterialRecipient materialRecipient = materialRecipientRepository
                .findByMaterial_IdAndRecipientId(materialId, recipientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_RECIPIENT_NOT_FOUND));

        if (!materialRecipient.getMaterial().getId().equals(materialId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        if (!materialRecipient.getAssignedByTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        materialParticipantOutboxPublisher.participantRemoved(material, materialRecipient);

        materialRecipientRepository.deleteById(materialRecipient.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public MaterialRecipientDto findById(UUID userId, UUID recipientId) {
        MaterialRecipient materialRecipient = materialRecipientRepository.findById(recipientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_RECIPIENT_NOT_FOUND));

        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND))
                .id();

        if (!materialRecipient.getAssignedByTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        return materialRecipientMapper.toDto(materialRecipient);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaterialRecipientDto> findByMaterialId(UUID userId, UUID materialId, Pageable pageable) {
        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

        Page<UUID> idsPage = materialRecipientRepository.findIds(materialId, tutorId, pageable);

        List<MaterialRecipient> materialRecipients = materialRecipientRepository
                .findAllByIdsInWithMaterial(idsPage.getContent());

        Map<UUID, MaterialRecipient> recipientMap = materialRecipients.stream()
                .collect(Collectors.toMap(
                        MaterialRecipient::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<MaterialRecipientDto> dtos = idsPage.getContent().stream()
                .map(recipientMap::get)
                .filter(Objects::nonNull)
                .map(materialRecipientMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, idsPage.getPageable(), idsPage.getTotalElements());
    }

    @Override
    @Transactional
    public void markSeen(UUID userId, UUID materialId) {
        UUID studentId = studentClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND)).id();

        MaterialRecipient materialRecipient = materialRecipientRepository
                .findByMaterial_IdAndRecipientId(materialId, studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND));

        if (!materialRecipient.isSeen()) {
            materialRecipient.setSeen(true);
            materialRecipientRepository.save(materialRecipient);
        }
    }
}
