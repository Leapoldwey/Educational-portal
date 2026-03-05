package org.example.scheduleservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.example.scheduleservice.entity.SlotInstance;
import org.example.scheduleservice.mapper.SlotInstanceMapper;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.example.scheduleservice.service.SlotInstanceGenerator;
import org.example.scheduleservice.service.SlotInstanceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SlotInstanceServiceImpl implements SlotInstanceService {
    private final SlotInstanceMapper slotInstanceMapper;
    private final SlotInstanceGenerator slotInstanceGenerator;
    private final SlotInstanceRepository slotInstanceRepository;

    @Value("${slot-instance.materialize-days}")
    private int MATERIALIZE_DAYS;

    @Override
    @Transactional
    public boolean claimSlotInstance(UUID instanceId, UUID bookingId) {
        int updated = slotInstanceRepository.claimSlotInstance(instanceId, bookingId);
        return updated == 1;
    }

    @Override
    public Page<SlotInstanceDto> findAvailableByTutorAndDateRange(UUID tutorId,
                                                                  LocalDate from,
                                                                  LocalDate to,
                                                                  Pageable pageable) {
        LocalDate start = from != null ? from : LocalDate.now();
        LocalDate end = to != null ? to : start.plusDays(MATERIALIZE_DAYS);

        Page<SlotInstance> slotInstances = slotInstanceRepository
                .findAvailableByTutorAndDateRange(tutorId, start, end, pageable);
        if (!slotInstances.hasContent()) {
            boolean generated = slotInstanceGenerator.generateForTutorIfNeeded(tutorId, start, end);
            if (generated) {
                slotInstances = slotInstanceRepository.findAvailableByTutorAndDateRange(tutorId, start, end, pageable);
            }
        }
        return slotInstances.map(slotInstanceMapper::toDto);
    }
}
