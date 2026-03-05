package org.example.scheduleservice.service;

import org.example.scheduleservice.dto.availability.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AvailabilitySlotService {
    CreatedAvailabilitySlot create(UUID userId, CreatingAvailabilitySlot creatingAvailabilitySlot);

    UpdatedAvailabilitySlot update(UUID availabilityId, UUID userId, UpdatingAvailabilitySlot updatingAvailabilitySlot);

    AvailabilitySlotDto findById(UUID availabilitySlotId);

    Page<AvailabilitySlotDto> findAllByTutorId(UUID tutorId, Pageable pageable);

    void deleteById(UUID availabilitySlotId, UUID userId);
}
