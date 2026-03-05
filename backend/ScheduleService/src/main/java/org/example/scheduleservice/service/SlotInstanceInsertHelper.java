package org.example.scheduleservice.service;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.enums.SlotInstanceStatus;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SlotInstanceInsertHelper {
    private final SlotInstanceRepository slotInstanceRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean insertIfNotExists(UUID id,
                                     UUID availabilityId,
                                     UUID tutorId,
                                     LocalDate date,
                                     LocalDateTime start,
                                     LocalDateTime end,
                                     SlotInstanceStatus status) {
        int updated = slotInstanceRepository.insertIfNotExistsNative(
                id,
                availabilityId,
                tutorId,
                date,
                start,
                end,
                status.name()
        );

        return updated == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deleteAvailabilitySlotWithAvailable(UUID availabilityId) {
        slotInstanceRepository
                .deleteByAvailabilitySlotIdAndDateGreaterOrEqualAndStatus(availabilityId, LocalDate.now());
    }
}