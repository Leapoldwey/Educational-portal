package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.aop.Auditable;
import org.example.tutorservice.dto.credential.*;
import org.example.tutorservice.entity.Attachment;
import org.example.tutorservice.entity.TutorCredential;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.enums.AttachmentStatus;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.TutorCredentialMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.AttachmentRepository;
import org.example.tutorservice.repository.TutorCredentialRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.service.TutorCredentialService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TutorCredentialServiceImpl implements TutorCredentialService {
    private final DynamicCounters counters;
    private final AttachmentRepository attachmentRepository;
    private final TutorCredentialMapper tutorCredentialMapper;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorCredentialRepository tutorCredentialRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_TUTOR_CREDENTIAL", entityType = "TutorCredential")
    public CreatedTutorCredential create(UUID userId, CreatingTutorCredential creatingTutorCredential) {
        TutorProfile tutorProfile = tutorProfileRepository.findByUserId(userId).
                orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND));

        if (creatingTutorCredential.attachmentId() == null) {
            throw new BusinessException(ErrorCode.ATTACHMENT_ID_IS_NULL);
        }

        Attachment attachment = attachmentRepository.findById(creatingTutorCredential.attachmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND, creatingTutorCredential.attachmentId()));
        if (!attachment.getUploaderId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
        }

        if (attachment.getStatus() != AttachmentStatus.VERIFIED) {
            throw new BusinessException(ErrorCode.ATTACHMENT_NOT_VERIFIED);
        }

        if (tutorCredentialRepository.existsByFileUrl(attachment.getStorageKey())) {
            throw new BusinessException(ErrorCode.CREDENTIAL_ALREADY_EXISTS);
        }

        UUID credentialId = UUID.randomUUID();
        TutorCredential tutorCredential = tutorCredentialMapper.toEntity(creatingTutorCredential);
        tutorCredential.setId(credentialId);
        tutorCredential.setTutor(tutorProfile);
        tutorCredential.setFileUrl(attachment.getStorageKey());
        tutorCredential.setUploadedAt(LocalDateTime.now());

        tutorCredentialRepository.save(tutorCredential);

        attachment.setCredentialId(credentialId);
        attachment.setStatus(AttachmentStatus.USED);
        attachmentRepository.save(attachment);

        counters.counter(
                "tutor.service.tutor-credential.processed_total",
                Tags.of("entity", "tutor-credential",
                        "operation", "created")
        ).increment();

        return tutorCredentialMapper.toCreatedDto(tutorCredential);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_TUTOR_CREDENTIAL", entityType = "TutorCredential")
    public UpdatedTutorCredential update(UUID userId,
                                         boolean isAdmin,
                                         UUID id,
                                         UpdatingTutorCredential updatingTutorCredential) {
        TutorCredential tutorCredential = tutorCredentialRepository.findByIdWithTutor(id).
                orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_CREDENTIAL_NOT_FOUND, id));

        if (!tutorCredential.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (updatingTutorCredential.attachmentId() != null) {
            Attachment newAtt = attachmentRepository.findById(updatingTutorCredential.attachmentId())
                    .orElseThrow(() ->
                            new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND, updatingTutorCredential.attachmentId()));

            if (!newAtt.getUploaderId().equals(userId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_MATERIAL);
            }
            if (newAtt.getStatus() != AttachmentStatus.VERIFIED) {
                throw new BusinessException(ErrorCode.ATTACHMENT_NOT_VERIFIED);
            }

            if (tutorCredentialRepository.existsByFileUrl(newAtt.getStorageKey()) &&
                    !tutorCredential.getFileUrl().equals(newAtt.getStorageKey())) {
                throw new BusinessException(ErrorCode.CREDENTIAL_ALREADY_EXISTS);
            }


            tutorCredential.setFileUrl(newAtt.getStorageKey());

            newAtt.setCredentialId(tutorCredential.getId());
            newAtt.setStatus(AttachmentStatus.USED);
            attachmentRepository.save(newAtt);

            String oldKey = tutorCredential.getFileUrl();
            Optional<Attachment> oldAttachment = attachmentRepository.findByStorageKey(oldKey);
            oldAttachment.ifPresent(att -> {
                att.setDeleted(true);
                att.setDeletedAt(Instant.now());
                attachmentRepository.save(att);
            });
        }

        tutorCredentialMapper.updatingFromDto(updatingTutorCredential, tutorCredential);
        tutorCredential.setVerified(false);

        tutorCredentialRepository.save(tutorCredential);

        counters.counter(
                "auth.service.tutor-credential.processed_total",
                Tags.of("entity", "tutor-credential",
                        "operation", "updated")
        ).increment();

        return tutorCredentialMapper.toUpdatedDto(tutorCredential);
    }

    @Override
    @Transactional(readOnly = true)
    public TutorCredentialDto findById(UUID id) {
        TutorCredential tutorCredential = tutorCredentialRepository.findByIdWithTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_CREDENTIAL_NOT_FOUND, id));

        return tutorCredentialMapper.toDto(tutorCredential);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TutorCredentialDto> findAllByTutorId(UUID id, Pageable pageable) {
        Page<UUID> idsPage = tutorCredentialRepository.findIdsByTutorId(id, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<TutorCredential> students = tutorCredentialRepository.findAllByIdInWithTutor(idsPage.getContent());

        Map<UUID, TutorCredential> byId = students.stream()
                .collect(Collectors.toMap(
                        TutorCredential::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<TutorCredentialDto> dtos = idsPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(tutorCredentialMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "DELETE_TUTOR_CREDENTIAL", entityType = "TutorCredential")
    public void deleteById(UUID userId, boolean isAdmin, UUID id) {
        TutorCredential tutorCredential = tutorCredentialRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_CREDENTIAL_NOT_FOUND, id));

        if (!tutorCredential.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        counters.counter(
                "tutor.service.tutor-credential.processed_total",
                Tags.of("entity", "tutor-credential",
                        "operation", "deleted")
        ).increment();

        tutorCredentialRepository.delete(tutorCredential);
    }
}
