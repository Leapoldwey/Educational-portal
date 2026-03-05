package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.aop.Auditable;
import org.example.tutorservice.dto.experience.*;
import org.example.tutorservice.entity.TutorExperience;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.TutorExperienceMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.TutorExperienceRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.service.TutorExperienceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TutorExperienceServiceImpl implements TutorExperienceService {
    private final DynamicCounters counters;
    private final TutorExperienceMapper tutorExperienceMapper;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorExperienceRepository tutorExperienceRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_TUTOR_EXPERIENCE", entityType = "TutorExperience")
    public CreatedTutorExperience create(UUID userId, CreatingTutorExperience creatingTutorExperience) {
        TutorProfile tutorProfile = tutorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND));

        if (creatingTutorExperience.startDate() != null && creatingTutorExperience.endDate() != null &&
                creatingTutorExperience.startDate().isAfter(creatingTutorExperience.endDate())) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }
        
        TutorExperience tutorExperience = tutorExperienceMapper.toEntity(creatingTutorExperience);
        tutorExperience.setId(UUID.randomUUID());
        tutorExperience.setTutor(tutorProfile);
        tutorExperienceRepository.save(tutorExperience);

        counters.counter(
                "tutor.service.tutor-experience.processed_total",
                Tags.of("entity", "tutor-experience",
                        "operation", "created")
        ).increment();

        return tutorExperienceMapper.toCreatedDto(tutorExperience);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_TUTOR_EXPERIENCE", entityType = "TutorExperience")
    public UpdatedTutorExperience update(UUID userId,
                                         boolean isAdmin,
                                         UUID id,
                                         UpdatingTutorExperience updatingTutorExperience) {
        TutorExperience tutorExperience = tutorExperienceRepository.findByIdWithTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_EXPERIENCE_NOT_FOUND, id));


        if (!tutorExperience.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (updatingTutorExperience.startDate() != null && updatingTutorExperience.endDate() != null
                && updatingTutorExperience.startDate().isAfter(updatingTutorExperience.endDate())) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }

        tutorExperienceMapper.updatingFromDto(updatingTutorExperience, tutorExperience);

        tutorExperienceRepository.save(tutorExperience);

        counters.counter(
                "tutor.service.tutor-experience.processed_total",
                Tags.of("entity", "tutor-experience",
                        "operation", "updated")
        ).increment();

        return tutorExperienceMapper.toUpdatedDto(tutorExperience);
    }

    @Override
    @Transactional(readOnly = true)
    public TutorExperienceDto findById(UUID id) {
        TutorExperience tutorExperience = tutorExperienceRepository.findByIdWithTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_EXPERIENCE_NOT_FOUND, id));

        return tutorExperienceMapper.toDto(tutorExperience);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TutorExperienceDto> findAllByTutorId(UUID id, Pageable pageable) {
        Page<UUID> idsPage = tutorExperienceRepository.findIdsByTutorId(id, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<TutorExperience> tutorExperienceList = tutorExperienceRepository
                .findAllByIdInWithTutor(idsPage.getContent());

        Map<UUID, TutorExperience> byId = tutorExperienceList.stream()
                        .collect(Collectors.toMap(
                                TutorExperience::getId,
                                Function.identity(),
                                (existing, replacement) -> existing)
                        );

        List<TutorExperienceDto> dtos = idsPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(tutorExperienceMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "DELETE_TUTOR_EXPERIENCE", entityType = "TutorExperience")
    public void deleteById(UUID userId, boolean isAdmin, UUID id) {
        TutorExperience tutorExperience = tutorExperienceRepository.findByIdWithTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_EXPERIENCE_NOT_FOUND, id));

        if (!tutorExperience.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        counters.counter(
                "tutor.service.tutor-experience.processed_total",
                Tags.of("entity", "tutor-experience",
                        "operation", "deleted")
        ).increment();

        tutorExperienceRepository.deleteById(id);
    }
}
