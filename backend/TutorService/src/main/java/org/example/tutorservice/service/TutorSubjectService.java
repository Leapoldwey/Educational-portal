package org.example.tutorservice.service;

import org.example.tutorservice.dto.tutorSubject.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TutorSubjectService {
    CreatedTutorSubject create(UUID userId, CreatingTutorSubject creatingTutorSubject);

    UpdatedTutorSubject update(UUID userId, boolean isAdmin, UUID id, UpdatingTutorSubject updatingTutorSubject);

    TutorSubjectDto findById(UUID id);

    Page<TutorSubjectDtos> findAll(Pageable pageable);

    void softDeleteById(UUID userId, boolean isAdmin, UUID id);

    void hardDeleteById(UUID userId, boolean isAdmin, UUID id);
}
