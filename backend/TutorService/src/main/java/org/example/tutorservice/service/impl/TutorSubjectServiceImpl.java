package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.aop.Auditable;
import org.example.tutorservice.dto.tutorSubject.*;
import org.example.tutorservice.entity.Subject;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.entity.TutorSubject;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.TutorSubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.SubjectRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.repository.TutorSubjectRepository;
import org.example.tutorservice.service.TutorSubjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TutorSubjectServiceImpl implements TutorSubjectService {
    private final DynamicCounters counters;
    private final SubjectRepository subjectRepository;
    private final TutorSubjectMapper tutorSubjectMapper;
    private final TutorSubjectRepository tutorSubjectRepository;
    private final TutorProfileRepository tutorProfileRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_TUTOR_SUBJECT", entityType = "TutorSubject")
    public CreatedTutorSubject create(UUID userId, CreatingTutorSubject creatingTutorSubject) {
        TutorProfile tutorProfile = tutorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_PROFILE_NOT_FOUND));

        Subject subject = subjectRepository.findById(creatingTutorSubject.subjectId())
                .orElseThrow(() -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, creatingTutorSubject.subjectId()));

        if (tutorSubjectRepository.existsByTutorIdAndSubjectId(tutorProfile.getId(), subject.getId())) {
            throw new BusinessException(ErrorCode.TUTOR_SUBJECT_ALREADY_EXISTS, tutorProfile.getId(), subject.getId());
        }

        TutorSubject tutorSubject = tutorSubjectMapper.toEntity(creatingTutorSubject);
        tutorSubject.setId(UUID.randomUUID());
        tutorSubject.setTutor(tutorProfile);
        tutorSubject.setSubject(subject);
        tutorSubject.setCreatedAt(LocalDateTime.now());

        tutorSubjectRepository.save(tutorSubject);

        counters.counter(
                "tutor.service.tutor-subject.processed_total",
                Tags.of("entity", "tutor-subject",
                        "operation", "created")
        ).increment();

        return tutorSubjectMapper.toCreatedDto(tutorSubject);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_TUTOR_SUBJECT", entityType = "TutorSubject")
    public UpdatedTutorSubject update(UUID userId, boolean isAdmin, UUID id, UpdatingTutorSubject updatingTutorSubject) {
        TutorSubject tutorSubject = tutorSubjectRepository.findByIdWithSubjectAndTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_SUBJECT_NOT_FOUND, id));

        if (!tutorSubject.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (updatingTutorSubject.subjectId() != null &&
                !updatingTutorSubject.subjectId().equals(tutorSubject.getSubject().getId())) {
            Subject newSubject = subjectRepository.findById(updatingTutorSubject.subjectId())
                    .orElseThrow(
                            () -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, updatingTutorSubject.subjectId())
                    );

            if (tutorSubjectRepository.existsByTutorIdAndSubjectId(
                    tutorSubject.getTutor().getId(),
                    newSubject.getId())
            ) {
                throw new BusinessException(
                        ErrorCode.TUTOR_SUBJECT_ALREADY_EXISTS,
                        tutorSubject.getTutor().getId(),
                        newSubject.getId()
                );
            }
            tutorSubject.setSubject(newSubject);
        }

        tutorSubjectMapper.updatingFromDto(updatingTutorSubject, tutorSubject);
        tutorSubject.setUpdatedAt(LocalDateTime.now());

        tutorSubjectRepository.save(tutorSubject);

        counters.counter(
                "tutor.service.tutor-subject.processed_total",
                Tags.of("entity", "tutor-subject",
                        "operation", "updated")
        ).increment();

        return tutorSubjectMapper.toUpdatedDto(tutorSubject);
    }

    @Override
    @Transactional(readOnly = true)
    public TutorSubjectDto findById(UUID id) {
        TutorSubject tutorSubject = tutorSubjectRepository.findByIdWithSubjectAndTutor(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_SUBJECT_NOT_FOUND, id));

        return tutorSubjectMapper.toDto(tutorSubject);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TutorSubjectDtos> findAll(Pageable pageable) {
        Page<UUID> idsPage = tutorSubjectRepository.findIds(pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<TutorSubject> tutorSubjects = tutorSubjectRepository
                .findAllByIdInWithSubjectAndTutor(idsPage.getContent());

        Map<UUID, TutorSubject> tutorSubjectMap = tutorSubjects.stream()
                .collect(Collectors.toMap(
                        TutorSubject::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<TutorSubjectDtos> dtos = idsPage.getContent().stream()
                .map(tutorSubjectMap::get)
                .filter(Objects::nonNull)
                .map(tutorSubjectMapper::toDtos)
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "SOFT_DELETE_TUTOR_SUBJECT", entityType = "TutorSubject")
    public void softDeleteById(UUID userId, boolean isAdmin, UUID id) {
        TutorSubject tutorSubject = tutorSubjectRepository.findByIdWithSubject(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_SUBJECT_NOT_FOUND, id));

        if (!tutorSubject.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        tutorSubject.setIsActive(false);
        tutorSubject.setUpdatedAt(LocalDateTime.now());
        tutorSubjectRepository.save(tutorSubject);

        counters.counter(
                "tutor.service.tutor-subject.processed_total",
                Tags.of("entity", "tutor-subject",
                        "operation", "soft-deleted")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "HARD_DELETE_TUTOR_SUBJECT", entityType = "TutorSubject")
    public void hardDeleteById(UUID userId, boolean isAdmin, UUID id) {
        TutorSubject tutorSubject = tutorSubjectRepository.findByIdWithSubject(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_SUBJECT_NOT_FOUND, id));

        if (!tutorSubject.getTutor().getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        tutorSubjectRepository.deleteById(id);

        counters.counter(
                "tutor.service.tutor-subject.processed_total",
                Tags.of("entity", "tutor-subject",
                        "operation", "hard-deleted")
        ).increment();
    }
}
