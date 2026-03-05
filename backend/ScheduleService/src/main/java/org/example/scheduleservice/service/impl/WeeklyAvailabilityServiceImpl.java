package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.aop.Auditable;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.weeklyAvailability.*;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;
import org.example.scheduleservice.entity.WeeklyAvailability;
import org.example.scheduleservice.entity.WeeklyTimeSlot;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.mapper.WeeklyAvailabilityMapper;
import org.example.scheduleservice.mapper.WeeklyTimeSlotMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.WeeklyAvailabilityRepository;
import org.example.scheduleservice.service.WeeklyAvailabilityService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WeeklyAvailabilityServiceImpl implements WeeklyAvailabilityService {
    private final DynamicCounters counters;
    private final ProfileResolver profileResolver;
    private final WeeklyTimeSlotMapper weeklyTimeSlotMapper;
    private final WeeklyAvailabilityMapper weeklyAvailabilityMapper;
    private final WeeklyAvailabilityRepository weeklyAvailabilityRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_WEEKLY_AVAILABILITY", entityType = "WeeklyAvailability")
    public CreatedWeeklyAvailability upsert(UUID userId, CreatingWeeklyAvailability availability) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        WeeklyAvailability weeklyAvailability = weeklyAvailabilityMapper.toEntity(availability);
        weeklyAvailability.setId(UUID.randomUUID());
        weeklyAvailability.setTutorId(tutorId);

        validateSlots(weeklyAvailability.getTimeSlots());

        if (weeklyAvailability.getTimeSlots() != null) {
            for (WeeklyTimeSlot slot : weeklyAvailability.getTimeSlots()) {
                slot.setId(UUID.randomUUID());
                slot.setWeeklyAvailability(weeklyAvailability);
            }
        }

        weeklyAvailabilityRepository.save(weeklyAvailability);

        counters.counter(
                "schedule.service.weekly-availability-reminder.processed_total",
                Tags.of("entity", "weekly-availability",
                        "operation", "created")
        ).increment();

        return weeklyAvailabilityMapper.toCreatedDto(weeklyAvailability);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATED_WEEKLY_AVAILABILITY", entityType = "WeeklyAvailability")
    public UpdatedWeeklyAvailability update(UUID availabilityId, UUID userId, UpdatingWeeklyAvailability availability) {
        WeeklyAvailability weeklyAvailability = findAndCheckOwner(availabilityId, userId);

        Map<UUID, WeeklyTimeSlot> existing = weeklyAvailability.getTimeSlots().stream()
                .collect(Collectors.toMap(WeeklyTimeSlot::getId, Function.identity()));

        List<WeeklyTimeSlot> updated = new ArrayList<>();

        for (UpdatingWeeklyTimeSlot slotDto : availability.timeSlots()) {
            WeeklyTimeSlot slot;
            if (slotDto.id() != null) {
                slot = existing.remove(slotDto.id());
                if (slot == null) {
                    throw new BusinessException(ErrorCode.TIME_SLOT_NOT_FOUND, slotDto.id());
                }
            } else {
                slot = new WeeklyTimeSlot();
                slot.setId(UUID.randomUUID());
                slot.setWeeklyAvailability(weeklyAvailability);
            }

            slot.setDayOfWeek(slotDto.dayOfWeek());
            slot.setStartTime(slotDto.startTime());
            slot.setEndTime(slotDto.endTime());

            updated.add(slot);
        }

        weeklyAvailability.getTimeSlots().clear();
        weeklyAvailability.getTimeSlots().addAll(updated);

        validateSlots(weeklyAvailability.getTimeSlots());

        weeklyAvailabilityRepository.save(weeklyAvailability);

        counters.counter(
                "schedule.service.weekly-availability-reminder.processed_total",
                Tags.of("entity", "weekly-availability",
                        "operation", "updated")
        ).increment();

        return weeklyAvailabilityMapper.toUpdatedDto(weeklyAvailability);
    }

    @Override
    @Transactional
    @Auditable(action = "CREATED_WEEKLY_TIME_SLOT", entityType = "WeeklyTimeSlot")
    public UpdatedWeeklyTimeSlot updateTimeSlot(UUID availabilityId, UUID slotId, UUID userId, UpdatingWeeklyTimeSlot dto) {
        WeeklyAvailability weeklyAvailability = findAndCheckOwner(availabilityId, userId);

        WeeklyTimeSlot slot = weeklyAvailability.getTimeSlots().stream()
                .filter(s -> s.getId().equals(slotId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.TIME_SLOT_NOT_FOUND));

        slot.setDayOfWeek(dto.dayOfWeek());
        slot.setStartTime(dto.startTime());
        slot.setEndTime(dto.endTime());

        validateSlots(weeklyAvailability.getTimeSlots());

        counters.counter(
                "schedule.service.weekly-availability-reminder.processed_total",
                Tags.of("entity", "weekly-availability",
                        "operation", "updated-time-slot")
        ).increment();

        return weeklyTimeSlotMapper.toUpdatedDto(slot);
    }


    @Override
    @Transactional(readOnly = true)
    public WeeklyAvailabilityDto findById(UUID id) {
        WeeklyAvailability weeklyAvailability = weeklyAvailabilityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WEEKLY_AVAILABILITY_NOT_FOUND, id));

        return weeklyAvailabilityMapper.toDto(weeklyAvailability);
    }

    @Override
    @Transactional(readOnly = true)
    public WeeklyAvailabilityDto findByTutorId(UUID tutorId) {
        WeeklyAvailability weeklyAvailability = weeklyAvailabilityRepository.findByTutorId(tutorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WEEKLY_AVAILABILITY_NOT_FOUND_BY_TUTOR_ID, tutorId));

        return weeklyAvailabilityMapper.toDto(weeklyAvailability);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WeeklyAvailabilityDto> findAllByTutorId(UUID tutorId, Pageable pageable) {
        Page<UUID> idsPage = weeklyAvailabilityRepository.findIdsByTutorId(tutorId, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<WeeklyAvailability> weeklyAvailabilityList = weeklyAvailabilityRepository
                .findAllByIdsInWithTimeSlot(idsPage.getContent());

        Map<UUID, WeeklyAvailability> byId = weeklyAvailabilityList.stream()
                .collect(Collectors.toMap(WeeklyAvailability::getId, Function.identity()));

        List<WeeklyAvailabilityDto> dtos = idsPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(weeklyAvailabilityMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_WEEKLY_AVAILABILITY", entityType = "WeeklyAvailability")
    public void deleteById(UUID id, UUID userId) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        WeeklyAvailability weeklyAvailability = weeklyAvailabilityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WEEKLY_AVAILABILITY_NOT_FOUND, id));

        if (!weeklyAvailability.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        weeklyAvailabilityRepository.delete(weeklyAvailability);

        counters.counter(
                "schedule.service.weekly-availability-reminder.processed_total",
                Tags.of("entity", "weekly-availability",
                        "operation", "deleted")
        ).increment();
    }

    private void validateSlots(List<WeeklyTimeSlot> slots) {
        if (slots == null || slots.isEmpty()) {
            return;
        }

        for (WeeklyTimeSlot s : slots) {
            if (!s.getStartTime().isBefore(s.getEndTime())) {
                throw new BusinessException(ErrorCode.INVALID_SLOT);
            }
        }

        Map<DayOfWeek, List<WeeklyTimeSlot>> byDay = slots.stream()
                .collect(Collectors.groupingBy(WeeklyTimeSlot::getDayOfWeek));

        for (Map.Entry<DayOfWeek, List<WeeklyTimeSlot>> e : byDay.entrySet()) {
            List<WeeklyTimeSlot> list = e.getValue();
            list.sort(Comparator.comparing(WeeklyTimeSlot::getStartTime));
            for (int i = 0; i < list.size() - 1; i++) {
                LocalTime endCurrent = list.get(i).getEndTime();
                LocalTime startNext = list.get(i + 1).getStartTime();
                if (!endCurrent.isBefore(startNext)) {
                    throw new BusinessException(ErrorCode.TIME_SLOTS_OVERLAP, e.getKey());
                }
            }
        }

        if (slots.size() > 50) {
            throw new BusinessException(ErrorCode.TOO_MANY_SLOTS);
        }
    }

    private WeeklyAvailability findAndCheckOwner(UUID availabilityId, UUID userId) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        WeeklyAvailability weeklyAvailability = weeklyAvailabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WEEKLY_AVAILABILITY_NOT_FOUND, availabilityId));

        if (!weeklyAvailability.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        return weeklyAvailability;
    }

}
