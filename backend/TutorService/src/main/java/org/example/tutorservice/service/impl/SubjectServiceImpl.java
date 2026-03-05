package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.aop.Auditable;
import org.example.tutorservice.dto.subject.*;
import org.example.tutorservice.entity.Subject;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.SubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.SubjectRepository;
import org.example.tutorservice.service.SubjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {
    private final DynamicCounters counters;
    private final SubjectMapper subjectMapper;
    private final SubjectRepository subjectRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_SUBJECT", entityType = "Subject")
    public CreatedSubject create(CreatingSubject creatingSubject) {
        Subject subject = subjectMapper.toEntity(creatingSubject);
        subject.setId(UUID.randomUUID());
        subject.setCreatedAt(LocalDateTime.now());

        String code = slugify(creatingSubject.name());

        if (subjectRepository.existsByCode(code)) {
            throw new BusinessException(ErrorCode.SUBJECT_ALREADY_EXISTS, code);
        }

        subject.setCode(code);
        subjectRepository.save(subject);

        counters.counter(
                "tutor.service.subject.processed_total",
                Tags.of("entity", "subject",
                        "operation", "created")
        ).increment();

        return subjectMapper.toCreatedDto(subject);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_SUBJECT", entityType = "Subject")
    public UpdatedSubject update(UUID id, UpdatingSubject updatingSubject) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, id));

        subjectMapper.updatingFromDto(updatingSubject, subject);
        subject.setUpdatedAt(LocalDateTime.now());

        subjectRepository.save(subject);

        counters.counter(
                "auth.service.subject.processed_total",
                Tags.of("entity", "subject",
                        "operation", "updated")
        ).increment();

        return subjectMapper.toUpdatedDto(subject);
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectDto findById(UUID id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, id));

        return subjectMapper.toDto(subject);
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectDto findByCode(String code) {
        Subject subject = subjectRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, code));

        return subjectMapper.toDto(subject);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SubjectDto> findAll(Pageable pageable) {
        Page<Subject> subjects = subjectRepository.findAll(pageable);

        return subjects.map(subjectMapper::toDto);
    }

    @Override
    public Page<SubjectDto> findSubjectByName(String name, Pageable pageable) {
        Page<Subject> subjects = subjectRepository.findAllByName(name, pageable);

        return subjects.map(subjectMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETE_SUBJECT", entityType = "Subject")
    public void deleteById(UUID id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUBJECT_NOT_FOUND, id));

        subjectRepository.delete(subject);

        counters.counter(
                "tutor.service.subject.processed_total",
                Tags.of("entity", "subject",
                        "operation", "deleted")
        ).increment();
    }

    private String slugify(String input) {
        if (input == null) {
            return null;
        }

        String lower = input.trim().toLowerCase();

        String slug = lower.replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("(^-|-$)", "");
        if (slug.isEmpty()) {
            slug = UUID.randomUUID().toString().substring(0, 8);
        }
        return slug;
    }

}
