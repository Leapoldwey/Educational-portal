package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Tags;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.core.tutor.TutorViewedEvent;
import org.example.tutorservice.aop.Auditable;
import org.example.tutorservice.dto.credential.TutorCredentialDto;
import org.example.tutorservice.dto.experience.TutorExperienceDto;
import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.dto.tutorSubject.TutorSubjectDto;
import org.example.tutorservice.entity.TutorCredential;
import org.example.tutorservice.entity.TutorExperience;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.entity.TutorSubject;
import org.example.tutorservice.enums.ProfileStatus;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.TutorCredentialMapper;
import org.example.tutorservice.mapper.TutorExperienceMapper;
import org.example.tutorservice.mapper.TutorProfileMapper;
import org.example.tutorservice.mapper.TutorSubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.TutorCredentialRepository;
import org.example.tutorservice.repository.TutorExperienceRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.repository.TutorSubjectRepository;
import org.example.tutorservice.service.OutboxPublisher;
import org.example.tutorservice.service.S3Service;
import org.example.tutorservice.service.S3StorageService;
import org.example.tutorservice.service.TutorProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TutorProfileServiceImpl implements TutorProfileService {
    private final S3Service s3Service;
    private final DynamicCounters counters;
    private final OutboxPublisher outboxPublisher;
    private final S3StorageService s3StorageService;
    private final TutorSubjectMapper tutorSubjectMapper;
    private final TutorProfileMapper tutorProfileMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TutorExperienceMapper tutorExperienceMapper;
    private final TutorCredentialMapper tutorCredentialMapper;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorSubjectRepository tutorSubjectRepository;
    private final TutorExperienceRepository tutorExperienceRepository;
    private final TutorCredentialRepository tutorCredentialRepository;

    @Transactional
    @Auditable(action = "CREATE_TUTOR_PROFILE", entityType = "TutorProfile")
    @Override
    public CreatedTutorProfile create(UUID userId,
                                      CreatingTutorProfile creatingTutorProfile,
                                      MultipartFile photo) {
        if (tutorProfileRepository.existsTutorProfileByUserId(userId)) {
            throw new BusinessException(ErrorCode.TUTOR_PROFILE_ALREADY_EXISTS, userId);
        }

        TutorProfile tutorProfile = tutorProfileMapper.toEntity(creatingTutorProfile);
        tutorProfile.setId(UUID.randomUUID());
        tutorProfile.setUserId(userId);
        tutorProfile.setStatus(ProfileStatus.DRAFT);
        tutorProfile.setCreatedAt(LocalDateTime.now());

        if (photo != null && !photo.isEmpty()) {
            String phUrl = s3StorageService.uploadPhoto("photos", photo);
            tutorProfile.setAvatarUrl(phUrl);
        }

        tutorProfileRepository.save(tutorProfile);

        outboxPublisher.createProfileEvent(
                tutorProfile.getId(),
                userId,
                tutorProfile.getDisplayName(),
                tutorProfile.getCreatedAt()
        );

        counters.counter(
                "tutor.service.tutor.processed_total",
                Tags.of("entity", "tutor",
                        "operation", "created")
        ).increment();

        return tutorProfileMapper.toCreatedDto(tutorProfile);
    }

    @Override
    @Transactional
    public TutorProfileDto activateTutorProfile(UUID tutorProfileId) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        tutorProfile.setStatus(ProfileStatus.ACTIVE);

        tutorProfileRepository.save(tutorProfile);

        outboxPublisher.activateProfileEvent(
                tutorProfile.getId(),
                tutorProfile.getUserId(),
                tutorProfile.getDisplayName(),
                LocalDateTime.now()
        );

        counters.counter(
                "tutor.service.tutor.processed_total",
                Tags.of("entity", "tutor",
                        "operation", "activated")
        ).increment();

        return tutorProfileMapper.toDto(tutorProfile);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_TUTOR_PROFILE", entityType = "TutorProfile")
    public UpdatedTutorProfile update(UUID userId,
                                      boolean isAdmin,
                                      UUID tutorProfileId,
                                      UpdatingTutorProfile updatingTutorProfile,
                                      MultipartFile photo) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        if (!tutorProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        tutorProfile.setUpdatedAt(LocalDateTime.now());

        tutorProfileMapper.updatingFromDto(updatingTutorProfile, tutorProfile);

        if (photo != null && !photo.isEmpty()) {
            s3StorageService.deletePhoto(tutorProfile.getAvatarUrl());
            String phUrl = s3StorageService.uploadPhoto("photos", photo);
            tutorProfile.setAvatarUrl(phUrl);
        }

        tutorProfileRepository.save(tutorProfile);

        outboxPublisher.updateProfileEvent(
                tutorProfile.getId(),
                userId,
                tutorProfile.getDisplayName(),
                tutorProfile.getCreatedAt()
        );

        counters.counter(
                "tutor.service.tutor.processed_total",
                Tags.of("entity", "tutor",
                        "operation", "updated")
        ).increment();

        return tutorProfileMapper.toUpdatedDto(tutorProfile);
    }

    @Override
    @Transactional(readOnly = true)
    public TutorProfileDto findTutorProfileById(UUID userId, UUID tutorProfileId, HttpServletRequest request) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        List<TutorExperience> experiences = tutorExperienceRepository.findByTutorId(tutorProfileId);
        List<TutorCredential> credentials = tutorCredentialRepository.findByTutorId(tutorProfileId);
        List<TutorSubject> tutorSubjects = tutorSubjectRepository.findByTutorIdWithSubject(tutorProfileId);

        List<TutorExperienceDto> experienceDtos = experiences.stream()
                .map(tutorExperienceMapper::toDto)
                .toList();

        List<TutorCredentialDto> credentialDtos = credentials.stream()
                .map(tutorCredentialMapper::toDto)
                .toList();

        List<TutorSubjectDto> subjectDtos = tutorSubjects.stream()
                .map(tutorSubjectMapper::toDto)
                .toList();

        String ip = extractClientIp(request);
        TutorViewedEvent ev = new TutorViewedEvent(
                tutorProfileId,
                userId,
                ip,
                request.getHeader("User-Agent"),
                Instant.now().toEpochMilli()
        );

        kafkaTemplate.send("tutor.viewed", tutorProfileId.toString(), ev);

        return new TutorProfileDto(
                tutorProfile.getId(),
                tutorProfile.getUserId(),
                tutorProfile.getDisplayName(),
                tutorProfile.getAvatarUrl(),
                tutorProfile.getBirthDate(),
                tutorProfile.getExperienceYears(),
                tutorProfile.getGrade(),
                tutorProfile.getStage(),
                tutorProfile.getBio(),
                tutorProfile.getHourlyRate(),
                tutorProfile.getLanguages(),
                tutorProfile.getLocation(),
                tutorProfile.getSex(),
                tutorProfile.isVisible(),
                tutorProfile.getStatus(),
                tutorProfile.getViews(),
                tutorProfile.getOrdersCount(),
                experienceDtos,
                credentialDtos,
                subjectDtos,
                tutorProfile.getCreatedAt(),
                tutorProfile.getUpdatedAt()
        );
    }

    @Override
    public TutorProfileDto findTutorById(UUID tutorProfileId) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        List<TutorExperience> experiences = tutorExperienceRepository.findByTutorId(tutorProfileId);
        List<TutorCredential> credentials = tutorCredentialRepository.findByTutorId(tutorProfileId);
        List<TutorSubject> tutorSubjects = tutorSubjectRepository.findByTutorIdWithSubject(tutorProfileId);

        List<TutorExperienceDto> experienceDtos = experiences.stream()
                .map(tutorExperienceMapper::toDto)
                .toList();

        List<TutorCredentialDto> credentialDtos = credentials.stream()
                .map(tutorCredentialMapper::toDto)
                .toList();

        List<TutorSubjectDto> subjectDtos = tutorSubjects.stream()
                .map(tutorSubjectMapper::toDto)
                .toList();

        return new TutorProfileDto(
                tutorProfile.getId(),
                tutorProfile.getUserId(),
                tutorProfile.getDisplayName(),
                tutorProfile.getAvatarUrl(),
                tutorProfile.getBirthDate(),
                tutorProfile.getExperienceYears(),
                tutorProfile.getGrade(),
                tutorProfile.getStage(),
                tutorProfile.getBio(),
                tutorProfile.getHourlyRate(),
                tutorProfile.getLanguages(),
                tutorProfile.getLocation(),
                tutorProfile.getSex(),
                tutorProfile.isVisible(),
                tutorProfile.getStatus(),
                tutorProfile.getViews(),
                tutorProfile.getOrdersCount(),
                experienceDtos,
                credentialDtos,
                subjectDtos,
                tutorProfile.getCreatedAt(),
                tutorProfile.getUpdatedAt()
        );
    }

    @Override
    public String getAvatarUrl(UUID tutorId) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorId));

        return s3Service.presignGetUrl(tutorProfile.getAvatarUrl(), Duration.ofMinutes(15));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TutorProfileDtos> findAllTutorProfile(Pageable pageable) {
        Page<UUID> idsPage = tutorProfileRepository.findActiveIds(pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<TutorProfile> tutors = tutorProfileRepository.findAllActiveByIdIn(idsPage.getContent());

        Map<UUID, TutorProfile> profileMap = tutors.stream()
                .collect(Collectors.toMap(
                        TutorProfile::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        Map<UUID, List<TutorSubjectDto>> subjectsByTutor = tutorSubjectRepository
                .findByTutorIdInWithSubject(idsPage.getContent())
                .stream()
                .map(tutorSubjectMapper::toDto)
                .collect(Collectors.groupingBy(
                        TutorSubjectDto::tutorId,
                        Collectors.toList()
                ));

        List<TutorProfileDtos> dtos = idsPage.getContent().stream()
                .map(profileMap::get)
                .filter(Objects::nonNull)
                .map(profile -> new TutorProfileDtos(
                        profile.getId(),
                        profile.getUserId(),
                        profile.getDisplayName(),
                        profile.getAvatarUrl(),
                        profile.getBirthDate(),
                        profile.getExperienceYears(),
                        profile.getGrade(),
                        profile.getStage(),
                        profile.getBio(),
                        profile.getHourlyRate(),
                        profile.getLanguages(),
                        profile.getLocation(),
                        profile.getSex(),
                        profile.isVisible(),
                        profile.getStatus(),
                        profile.getViews(),
                        profile.getOrdersCount(),
                        subjectsByTutor.getOrDefault(profile.getId(), List.of()),
                        profile.getCreatedAt(),
                        profile.getUpdatedAt()))
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TutorProfileDtos> findAllTutorsByStatus(ProfileStatus status, Pageable pageable) {
        Page<UUID> idsPage = tutorProfileRepository.findIdsByStatus(status, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<TutorProfile> tutors = tutorProfileRepository
                .findAllWithStatusByIdIn(status, idsPage.getContent());

        Map<UUID, TutorProfile> profileMap = tutors.stream()
                .collect(Collectors.toMap(
                        TutorProfile::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        Map<UUID, List<TutorSubjectDto>> subjectsByTutor = tutorSubjectRepository
                .findByTutorIdInWithSubject(idsPage.getContent())
                .stream()
                .map(tutorSubjectMapper::toDto)
                .collect(Collectors.groupingBy(
                        TutorSubjectDto::tutorId,
                        Collectors.toList()
                ));

        List<TutorProfileDtos> dtos = toDtos(idsPage, subjectsByTutor, profileMap);

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    public void activateAllTutors(boolean isAdmin) {
        if (isAdmin) {
            tutorProfileRepository.updateTutorProfileActivateAll();
        } else {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }

    @Override
    public TutorProfileDto findByUserId(UUID userId) {
        TutorProfile tutorProfile = tutorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND));

        return tutorProfileMapper.toDto(tutorProfile);
    }

    @Override
    @Transactional
    @Auditable(action = "SOFT_DELETE_TUTOR_PROFILE", entityType = "TutorProfile")
    public void softDelete(UUID userId, boolean isAdmin, UUID tutorProfileId) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        if (!tutorProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        tutorProfile.setStatus(ProfileStatus.ARCHIVED);
        tutorProfile.setUpdatedAt(LocalDateTime.now());

        tutorProfileRepository.save(tutorProfile);

        counters.counter(
                "tutor.service.tutor.processed_total",
                Tags.of("entity", "tutor",
                        "operation", "soft-deleted")
        ).increment();

        outboxPublisher.deleteProfileEvent(
                tutorProfile.getId()
        );
    }

    @Override
    @Transactional
    @Auditable(action = "HARD_DELETE_TUTOR_PROFILE", entityType = "TutorProfile")
    public void hardDelete(UUID userId, boolean isAdmin, UUID tutorProfileId) {
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutorProfileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND, tutorProfileId));

        if (!tutorProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        tutorProfileRepository.deleteById(tutorProfileId);

        counters.counter(
                "auth.service.tutor.processed_total",
                Tags.of("entity", "tutor",
                        "operation", "hard-deleted")
        ).increment();

        outboxPublisher.deleteProfileEvent(
                tutorProfile.getId()
        );
    }

    private List<TutorProfileDtos> toDtos(Page<UUID> idsPage,
                                          Map<UUID, List<TutorSubjectDto>> subjectsByTutor,
                                          Map<UUID, TutorProfile> profileMap) {
        return idsPage.getContent().stream()
                .map(profileMap::get)
                .filter(Objects::nonNull)
                .map(profile -> new TutorProfileDtos(
                        profile.getId(),
                        profile.getUserId(),
                        profile.getDisplayName(),
                        profile.getAvatarUrl(),
                        profile.getBirthDate(),
                        profile.getExperienceYears(),
                        profile.getGrade(),
                        profile.getStage(),
                        profile.getBio(),
                        profile.getHourlyRate(),
                        profile.getLanguages(),
                        profile.getLocation(),
                        profile.getSex(),
                        profile.isVisible(),
                        profile.getStatus(),
                        profile.getViews(),
                        profile.getOrdersCount(),
                        subjectsByTutor.getOrDefault(profile.getId(), List.of()),
                        profile.getCreatedAt(),
                        profile.getUpdatedAt()))
                .toList();
    }

    private String extractClientIp(HttpServletRequest req) {
        String f = req.getHeader("X-Forwarded-For");
        if (f != null && !f.isBlank()) return f.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
