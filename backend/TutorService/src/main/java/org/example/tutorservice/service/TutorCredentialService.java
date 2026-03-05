package org.example.tutorservice.service;

import org.example.tutorservice.dto.credential.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TutorCredentialService {
    CreatedTutorCredential create(UUID userId, CreatingTutorCredential creatingTutorCredential);

    UpdatedTutorCredential update(UUID userId,
                                  boolean isAdmin,
                                  UUID id,
                                  UpdatingTutorCredential updatingTutorCredential
    );

    TutorCredentialDto findById(UUID id);

    Page<TutorCredentialDto> findAllByTutorId(UUID id, Pageable pageable);

    void deleteById(UUID userId, boolean isAdmin, UUID id);
}
