package org.example.scheduleservice.service;

import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface SlotInstanceService {
    boolean claimSlotInstance(UUID instanceId, UUID bookingId);

    Page<SlotInstanceDto> findAvailableByTutorAndDateRange(UUID tutorId, LocalDate from, LocalDate to, Pageable pageable);
}
