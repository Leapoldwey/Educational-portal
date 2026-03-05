package org.example.materialservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.materialservice.aop.Auditable;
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
import org.example.materialservice.service.MaterialService;
import org.example.materialservice.service.S3StorageService;
import org.example.materialservice.service.client.StudentClient;
import org.example.materialservice.service.client.TutorClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialServiceImpl implements MaterialService {
    private final TutorClient tutorClient;
    private final DynamicCounters counters;
    private final StudentClient studentClient;
    private final MaterialMapper materialMapper;
    private final S3StorageService s3StorageService;
    private final MaterialRepository materialRepository;
    private final AttachmentRepository attachmentRepository;
    private final MaterialRecipientRepository materialRecipientRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_MATERIAL", entityType = "Material")
    public CreatedMaterial create(UUID userId, CreatingMaterial creatingMaterial) {
        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

        if (creatingMaterial.attachmentId() == null) {
            throw new BusinessException(ErrorCode.ATTACHMENT_ID_IS_NULL);
        }

        Attachment attachment = attachmentRepository.findById(creatingMaterial.attachmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND, creatingMaterial.attachmentId()));
        if (!attachment.getUploaderId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        if (attachment.getStatus() != AttachmentStatus.VERIFIED) {
            throw new BusinessException(ErrorCode.ATTACHMENT_NOT_VERIFIED);
        }

        if (materialRepository.existsByS3Key(attachment.getStorageKey())) {
            throw new BusinessException(ErrorCode.MATERIAL_ALREADY_EXISTS);
        }

        UUID materialId = UUID.randomUUID();
        Material material = materialMapper.toEntity(creatingMaterial);
        material.setId(materialId);
        material.setTutorId(tutorId);
        material.setS3Key(attachment.getStorageKey());
        material.setContentType(attachment.getContentType());
        material.setSizeBytes(attachment.getSize());
        material.setCreatedAt(Instant.now());

        materialRepository.save(material);

        attachment.setMaterialId(materialId);
        attachment.setStatus(AttachmentStatus.USED);
        attachmentRepository.save(attachment);

        counters.counter(
                "material.service.material.processed_total",
                Tags.of("entity", "material",
                        "operation", "created")
        ).increment();

        return materialMapper.toCreatedDto(material);
    }

    @Transactional
    @Auditable(action = "UPDATED_MATERIAL", entityType = "Material")
    public UpdatedMaterial updateById(UUID materialId, UUID userId, UpdatingMaterial updatingMaterial) {
        UUID tutorId = tutorClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId));

        if (!material.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        if (updatingMaterial.attachmentId() != null) {
            Attachment newAtt = attachmentRepository.findById(updatingMaterial.attachmentId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND, updatingMaterial.attachmentId()));

            if (!newAtt.getUploaderId().equals(userId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
            }
            if (newAtt.getStatus() != AttachmentStatus.VERIFIED) {
                throw new BusinessException(ErrorCode.ATTACHMENT_NOT_VERIFIED);
            }

            if (materialRepository.existsByS3Key(newAtt.getStorageKey()) && !material.getS3Key().equals(newAtt.getStorageKey())) {
                throw new BusinessException(ErrorCode.MATERIAL_ALREADY_EXISTS);
            }


            material.setS3Key(newAtt.getStorageKey());
            material.setContentType(newAtt.getContentType());
            material.setSizeBytes(newAtt.getSize());

            newAtt.setMaterialId(material.getId());
            newAtt.setStatus(AttachmentStatus.USED);
            attachmentRepository.save(newAtt);

            String oldKey = material.getS3Key();
            Optional<Attachment> oldAttachment = attachmentRepository.findByStorageKey(oldKey);
            oldAttachment.ifPresent(att -> {
                att.setDeleted(true);
                att.setDeletedAt(Instant.now());
                attachmentRepository.save(att);
            });
        }

        materialMapper.updateFromDto(updatingMaterial, material);
        material.setUpdatedAt(Instant.now());

        materialRepository.save(material);

        counters.counter(
                "material.service.material.processed_total",
                Tags.of("entity", "material", "operation", "updated")
        ).increment();

        return materialMapper.toUpdatedDto(material);
    }

    @Override
    @Transactional(readOnly = true)
    public MaterialDto findById(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId));

        if (material.isDeleted()) {
            throw new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId);
        }

        if (material.getVisibility().equals(Visibility.PUBLIC)) {
            return materialMapper.toDto(material);
        }

        if (isAdmin) {
            return materialMapper.toDto(material);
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

            if (!materialRecipientRepository.existsByMaterialIdAndRecipientId(materialId, studentId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
            }
        } else {
            throw new BusinessException(ErrorCode.INVALID_ACTOR_TYPE);
        }

        return materialMapper.toDto(material);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaterialDto> findAll(UUID userId, ActorType actorType, Pageable pageable) {
        Page<UUID> idsPage;

        if (actorType.equals(ActorType.TUTOR)) {
            UUID tutorId = tutorClient.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND)).id();

            idsPage = materialRepository.findIdsByTutorId(tutorId, pageable);
        } else if (actorType.equals(ActorType.STUDENT)) {
            UUID studentId = studentClient.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND)).id();

            idsPage = materialRepository.findIdsByStudentId(studentId, pageable);
        } else {
            throw new BusinessException(ErrorCode.INVALID_ACTOR_TYPE);
        }

        List<Material> materials = materialRepository.findAllByIdIn(idsPage.getContent());

        Map<UUID, Material> materialMap = materials.stream()
                .collect(Collectors.toMap(
                        Material::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<MaterialDto> dtos = idsPage.getContent().stream()
                .map(materialMap::get)
                .filter(Objects::nonNull)
                .map(materialMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    public Page<MaterialDto> findAllByTutorId(UUID userId, UUID tutorId, Pageable pageable) {
        Page<Material> materials = materialRepository.findAllByTutorId(tutorId, pageable);

        return materials.map(materialMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_MATERIAL", entityType = "Material")
    public void deleteById(UUID materialId, UUID userId, boolean isAdmin) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATERIAL_NOT_FOUND, materialId));

        if (!material.getTutorId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        material.setDeleted(true);
        material.setDeletedAt(Instant.now());

        materialRepository.save(material);

        Optional<Attachment> attachmentOpt = attachmentRepository.findByMaterialId(materialId);
        if (attachmentOpt.isPresent()) {
            Attachment att = attachmentOpt.get();
            att.setDeleted(true);
            att.setDeletedAt(Instant.now());
            attachmentRepository.save(att);
            try {
                s3StorageService.deleteFile(att.getStorageKey());
                attachmentRepository.delete(att);
            } catch (BusinessException be) {
                log.warn("Failed to delete attachment", be);
                return;
            }
        }

        counters.counter(
                "material.service.material.processed_total",
                Tags.of("entity", "material",
                        "operation", "deleted")
        ).increment();
    }
}
