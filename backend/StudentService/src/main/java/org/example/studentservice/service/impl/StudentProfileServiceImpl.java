package org.example.studentservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.studentservice.aop.Auditable;
import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.dto.profile.*;
import org.example.studentservice.entity.StudentPreference;
import org.example.studentservice.entity.StudentProfile;
import org.example.studentservice.enums.ProfileStatus;
import org.example.studentservice.exception.BusinessException;
import org.example.studentservice.exception.ErrorCode;
import org.example.studentservice.mapper.StudentPreferenceMapper;
import org.example.studentservice.mapper.StudentProfileMapper;
import org.example.studentservice.metrics.DynamicCounters;
import org.example.studentservice.repository.StudentProfileRepository;
import org.example.studentservice.service.OutboxPublisher;
import org.example.studentservice.service.S3Service;
import org.example.studentservice.service.S3StorageService;
import org.example.studentservice.service.StudentProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentProfileServiceImpl implements StudentProfileService {
    private final S3Service s3Service;
    private final DynamicCounters counters;
    private final OutboxPublisher outboxPublisher;
    private final S3StorageService s3StorageService;
    private final StudentProfileMapper studentProfileMapper;
    private final StudentPreferenceMapper studentPreferenceMapper;
    private final StudentProfileRepository studentProfileRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_STUDENT_PROFILE", entityType = "StudentProfile")
    public CreatedStudentProfile create(UUID userId,
                                        CreatingStudentProfile creatingStudentProfile,
                                        MultipartFile photo) {
        if (studentProfileRepository.existsByUserId(userId)) {
            throw new BusinessException(ErrorCode.STUDENT_PROFILE_ALREADY_EXISTS, userId);
        }

        StudentProfile studentProfile = studentProfileMapper.toEntity(creatingStudentProfile);
        studentProfile.setId(UUID.randomUUID());
        studentProfile.setUserId(userId);
        studentProfile.setCreatedAt(LocalDateTime.now());
        studentProfile.setStatus(ProfileStatus.ACTIVE);

        if (creatingStudentProfile.preferences() != null) {
            StudentPreference preferences =
                    studentPreferenceMapper.toEntity(creatingStudentProfile.preferences());
            preferences.setId(UUID.randomUUID());
            preferences.setStudent(studentProfile);
            preferences.setCreatedAt(LocalDateTime.now());
            studentProfile.setPreferences(preferences);
        }

            if (photo != null && !photo.isEmpty()) {
                String phUrl = s3StorageService.uploadPhoto("photos", photo);
                studentProfile.setAvatarUrl(phUrl);
            }

        studentProfileRepository.save(studentProfile);

        outboxPublisher.createProfileEvent(
                studentProfile.getId(),
                studentProfile.getUserId(),
                studentProfile.getDisplayName(),
                LocalDateTime.now()
        );


        counters.counter(
                "student.service.student.processed_total",
                Tags.of("entity", "student",
                        "operation", "created")
        ).increment();

        return studentProfileMapper.toCreatedDto(studentProfile);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_STUDENT_PROFILE", entityType = "StudentProfile")
    public UpdatedStudentProfile updateStudent(UUID id,
                                               boolean isAdmin,
                                               UUID userId,
                                               UpdatingStudentProfile updatingStudentProfile,
                                               MultipartFile photo) {
        StudentProfile studentProfile = studentProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, id));

        if (!studentProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        studentProfileMapper.updatingFromDto(updatingStudentProfile, studentProfile);
        studentProfile.setUpdatedAt(LocalDateTime.now());

        if (photo != null && !photo.isEmpty()) {
            if (studentProfile.getAvatarUrl() != null) {
                s3StorageService.deletePhoto(studentProfile.getAvatarUrl());
            }
            String phUrl = s3StorageService.uploadPhoto("photos", photo);
            studentProfile.setAvatarUrl(phUrl);
        }

        studentProfileRepository.save(studentProfile);

        counters.counter(
                "student.service.student.processed_total",
                Tags.of("entity", "student",
                        "operation", "updated")
        ).increment();

        return studentProfileMapper.toUpdatedDto(studentProfile);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_STUDENT_PREFERENCE", entityType = "StudentProfile")
    public UpdatedStudentPreference updatePreference(UUID studentId,
                                                     boolean isAdmin,
                                                     UUID userId,
                                                     UpdatingStudentPreference updatingStudentPreference) {
        StudentProfile profile = studentProfileRepository.findByIdWithPreference(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        if (!profile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        StudentPreference preference = profile.getPreferences();

        if (preference == null) {
            preference = studentPreferenceMapper.toEntity(updatingStudentPreference);
            preference.setId(UUID.randomUUID());
            preference.setStudent(profile);
            preference.setCreatedAt(LocalDateTime.now());
            profile.setPreferences(preference);
        } else {
            studentPreferenceMapper.updatingFromDto(updatingStudentPreference, preference);
            preference.setUpdatedAt(LocalDateTime.now());
            preference.setStudent(profile);
        }

        studentProfileRepository.save(profile);

        return studentPreferenceMapper.toUpdatedDto(preference);
    }

    @Override
    public String getAvatarUrl(UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        if (studentProfile.getAvatarUrl() == null) {
            return null;
        }
        return s3Service.presignGetUrl(studentProfile.getAvatarUrl(), Duration.ofMinutes(15));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentProfileDto findById(UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findByIdWithPreference(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        return studentProfileMapper.toDto(studentProfile);
    }

    @Override
    public StudentSlimDto findSlimById(UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        return studentProfileMapper.toSlimDto(studentProfile);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentProfileDto findByUserId(UUID userId) {
        StudentProfile studentProfile = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND_BY_USER, userId));

        return studentProfileMapper.toDto(studentProfile);
    }

    @Override
    public StudentPreferenceDto findPreferenceForStudent(UUID studentId, UUID userId) {
        StudentProfile studentProfile = studentProfileRepository.findByIdWithPreference(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        return studentPreferenceMapper.toDto(studentProfile.getPreferences());
    }

    @Override
    public Page<StudentProfileForSearching> findStudentByName(String name, Pageable pageable) {
        Page<StudentProfile> profiles = studentProfileRepository.findAllByName(name, pageable);

        return profiles.map(studentProfileMapper::toSearchDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StudentProfileDto> findAll(Pageable pageable) {
        Page<UUID> idsPage = studentProfileRepository.findIds(pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<StudentProfile> students = studentProfileRepository.findAllByIdInWithPreference(idsPage.getContent());

        Map<UUID, StudentProfile> byId = students.stream()
                .collect(Collectors.toMap(
                        StudentProfile::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<StudentProfileDto> dtos = idsPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(studentProfileMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    public StudentProfileDto activateStudentProfile(UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND_BY_USER, studentId));

        studentProfile.setStatus(ProfileStatus.ACTIVE);
        studentProfileRepository.save(studentProfile);

        counters.counter(
                "student.service.student.processed_total",
                Tags.of("entity", "student",
                        "operation", "activated")
        ).increment();

        return studentProfileMapper.toDto(studentProfile);
    }

    @Override
    @Transactional
    @Auditable(action = "SOFT_DELETE_STUDENT_PROFILE", entityType = "StudentProfile")
    public void softDeleteById(UUID userId, boolean isAdmin, UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        if (!studentProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        studentProfile.setStatus(ProfileStatus.ARCHIVED);
        studentProfile.setUpdatedAt(LocalDateTime.now());

        studentProfileRepository.save(studentProfile);

        counters.counter(
                "student.service.student.processed_total",
                Tags.of("entity", "student",
                        "operation", "soft-deleted")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "HARD_DELETE_STUDENT_PROFILE", entityType = "StudentProfile")
    public void hardDeleteById(UUID userId, boolean isAdmin, UUID studentId) {
        StudentProfile studentProfile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_PROFILE_NOT_FOUND, studentId));

        if (!studentProfile.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        studentProfileRepository.deleteById(studentId);

        counters.counter(
                "student.service.student.processed_total",
                Tags.of("entity", "student",
                        "operation", "hard-deleted")
        ).increment();
    }
}
