package org.example.materialservice.service;

import org.example.materialservice.dto.material.*;
import org.example.materialservice.enums.ActorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface MaterialService {
    CreatedMaterial create(UUID userId, CreatingMaterial creatingMaterial);

    UpdatedMaterial updateById(UUID materialId, UUID userId, UpdatingMaterial updatingMaterial);

    MaterialDto findById(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin);

    Page<MaterialDto> findAll(UUID userId, ActorType actorType, Pageable pageable);

    Page<MaterialDto> findAllByTutorId(UUID userId, UUID tutorId, Pageable pageable);

    void deleteById(UUID materialId, UUID userId, boolean isAdmin);
}
