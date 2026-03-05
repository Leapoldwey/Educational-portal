package org.example.scheduleservice.service;

import org.example.scheduleservice.dto.weeklyAvailability.*;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WeeklyAvailabilityService {
    CreatedWeeklyAvailability upsert(UUID userId, CreatingWeeklyAvailability availability);

    UpdatedWeeklyAvailability update(UUID availabilityId, UUID userId, UpdatingWeeklyAvailability availability);

    UpdatedWeeklyTimeSlot updateTimeSlot(UUID availabilityId, UUID slotId, UUID userId, UpdatingWeeklyTimeSlot dto);

    WeeklyAvailabilityDto findById(UUID id);

    WeeklyAvailabilityDto findByTutorId(UUID tutorId);

    Page<WeeklyAvailabilityDto> findAllByTutorId(UUID tutorId, Pageable pageable);

    void deleteById(UUID id, UUID userId);
}
