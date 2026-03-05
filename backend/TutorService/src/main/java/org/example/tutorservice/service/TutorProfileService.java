package org.example.tutorservice.service;

import jakarta.servlet.http.HttpServletRequest;
import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.enums.ProfileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface TutorProfileService {
    CreatedTutorProfile create(UUID userId,
                               CreatingTutorProfile creatingTutorProfile,
                               MultipartFile photo);

    TutorProfileDto activateTutorProfile(UUID tutorProfileId);

    UpdatedTutorProfile update(UUID userId,
                               boolean isAdmin,
                               UUID tutorProfileId,
                               UpdatingTutorProfile updatedTutorProfile,
                               MultipartFile photo);

    TutorProfileDto findTutorProfileById(UUID userId, UUID tutorProfileId, HttpServletRequest request);

    TutorProfileDto findTutorById(UUID tutorProfileId);

    String getAvatarUrl(UUID tutorId);

    Page<TutorProfileDtos> findAllTutorProfile(Pageable pageable);

    Page<TutorProfileDtos> findAllTutorsByStatus(ProfileStatus status, Pageable pageable);

    void activateAllTutors(boolean isAdmin);

    TutorProfileDto findByUserId(UUID userId);

    void softDelete(UUID userId, boolean isAdmin, UUID tutorProfileId);

    void hardDelete(UUID userId, boolean isAdmin, UUID tutorProfileId);
}
