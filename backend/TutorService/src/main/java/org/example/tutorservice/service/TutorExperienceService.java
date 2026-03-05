package org.example.tutorservice.service;

import org.example.tutorservice.dto.experience.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TutorExperienceService {
    CreatedTutorExperience create(UUID userId, CreatingTutorExperience creatingTutorExperience);

    UpdatedTutorExperience update(UUID userId, boolean isAdmin, UUID id, UpdatingTutorExperience updatingTutorExperience);

    TutorExperienceDto findById(UUID id);

    Page<TutorExperienceDto> findAllByTutorId(UUID id, Pageable pageable);

    void deleteById(UUID userId, boolean isAdmin, UUID id);
}
