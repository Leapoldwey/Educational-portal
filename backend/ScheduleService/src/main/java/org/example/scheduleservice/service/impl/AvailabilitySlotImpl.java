package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.scheduleservice.aop.Auditable;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.availability.*;
import org.example.scheduleservice.entity.AvailabilitySlot;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.mapper.AvailabilitySlotMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.AvailabilitySlotRepository;
import org.example.scheduleservice.service.AvailabilitySlotService;
import org.example.scheduleservice.service.SlotInstanceGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvailabilitySlotImpl implements AvailabilitySlotService {
    private final DynamicCounters counters;
    private final Executor slotInstanceExecutor;
    private final ProfileResolver profileResolver;
    private final SlotInstanceGenerator slotInstanceGenerator;
    private final AvailabilitySlotMapper availabilitySlotMapper;
    private final AvailabilitySlotRepository availabilitySlotRepository;

    @Value("${slot-instance.materialize-days}")
    private int MATERIALIZE_DAYS;

    @Override
    @Transactional
    @Auditable(action = "CREATED_AVAILABILITY_SLOT", entityType = "AvailabilitySlot")
    public CreatedAvailabilitySlot create(UUID userId, CreatingAvailabilitySlot creatingAvailabilitySlot) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        isOverlapping(
                tutorId,
                creatingAvailabilitySlot.dayOfWeek(),
                creatingAvailabilitySlot.startTime(),
                creatingAvailabilitySlot.endTime()
        );

        validateTime(creatingAvailabilitySlot.startTime(), creatingAvailabilitySlot.endTime());

        AvailabilitySlot availabilitySlot = availabilitySlotMapper.toEntity(creatingAvailabilitySlot);
        availabilitySlot.setId(UUID.randomUUID());
        availabilitySlot.setTutorId(tutorId);

        availabilitySlotRepository.save(availabilitySlot);

        slotInstanceGenerator.generateOnCreate(availabilitySlot);

        CompletableFuture.runAsync(() ->
                slotInstanceGenerator.generateForSlot(
                        availabilitySlot,
                        LocalDate.now(),
                        LocalDate.now().plusDays(MATERIALIZE_DAYS)
                ), slotInstanceExecutor
        ).whenComplete((r, ex) -> {
            if (ex != null) {
                log.error("async generated failed for availability {}", availabilitySlot.getId(), ex);
            } else {
                log.info("async generated finished for availability {}", availabilitySlot.getId());
            }
        });

        counters.counter(
                "schedule.service.availability-slot.processed_total",
                Tags.of("entity", "availability-slot",
                        "operation", "created")
        ).increment();

        return availabilitySlotMapper.toCreatedDto(availabilitySlot);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATED_AVAILABILITY_SLOT", entityType = "AvailabilitySlot")
    public UpdatedAvailabilitySlot update(UUID availabilityId, UUID userId, UpdatingAvailabilitySlot updatingAvailabilitySlot) {
        AvailabilitySlot availabilitySlot = availabilitySlotRepository.findById(availabilityId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.AVAILABILITY_SLOT_NOT_FOUND,
                        availabilityId)
                );


        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));


        validateAccess(userId, availabilitySlot);

        isOverlappingExcludingSelf(
                tutorId,
                updatingAvailabilitySlot.dayOfWeek(),
                updatingAvailabilitySlot.startTime(),
                updatingAvailabilitySlot.endTime(),
                availabilityId
        );

        validateTime(updatingAvailabilitySlot.startTime(), updatingAvailabilitySlot.endTime());

        availabilitySlotMapper.updatingFromDto(updatingAvailabilitySlot, availabilitySlot);

        availabilitySlotRepository.save(availabilitySlot);

        CompletableFuture.runAsync(() ->
                        slotInstanceGenerator.regenerateOnUpdate(availabilitySlot),
                slotInstanceExecutor
        ).whenComplete((r, ex) -> {
            if (ex != null) {
                log.error("async regenerate failed for availability {}", availabilitySlot.getId(), ex);
            } else {
                log.info("async regenerate finished for availability {}", availabilitySlot.getId());
            }
        });

        counters.counter(
                "schedule.service.availability-slot.processed_total",
                Tags.of("entity", "availability-slot",
                        "operation", "updated")
        ).increment();

        return availabilitySlotMapper.toUpdatedDto(availabilitySlot);
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilitySlotDto findById(UUID availabilitySlotId) {
        AvailabilitySlot availabilitySlot = availabilitySlotRepository.findById(availabilitySlotId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AVAILABILITY_SLOT_NOT_FOUND, availabilitySlotId));

        return availabilitySlotMapper.toDto(availabilitySlot);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AvailabilitySlotDto> findAllByTutorId(UUID tutorId, Pageable pageable) {
        Page<AvailabilitySlot> page = availabilitySlotRepository.findAllByTutorId(tutorId, pageable);

        return page.map(availabilitySlotMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_AVAILABILITY_SLOT", entityType = "AvailabilitySlot")
    public void deleteById(UUID availabilitySlotId, UUID userId) {
        AvailabilitySlot availabilitySlot = availabilitySlotRepository.findById(availabilitySlotId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AVAILABILITY_SLOT_NOT_FOUND, availabilitySlotId));

        validateAccess(userId, availabilitySlot);

        long cnt = availabilitySlotRepository
                .countConfirmedBookingsForAvailability(availabilitySlotId, LocalDate.now());
        if (cnt > 0) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_SLOT_WITH_BOOKINGS);
        }

        availabilitySlotRepository.deleteById(availabilitySlotId);

//        slotInstanceRepository
//                .deleteByAvailabilitySlotIdAndDateGreaterOrEqualAndStatus(availabilitySlotId, LocalDate.now());

        counters.counter(
                "schedule.service.availability-slot.processed_total",
                Tags.of("entity", "availability-slot",
                        "operation", "deleted")
        ).increment();
    }

    private void validateTime(LocalTime startTime, LocalTime endTime) {
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.INVALID_SLOT);
        }
    }

    private void isOverlapping(UUID tutorId, DayOfWeek dayOfWeek, LocalTime start, LocalTime end) {
        if (availabilitySlotRepository.existsOverlapping(tutorId, dayOfWeek, start, end)) {
            throw new BusinessException(ErrorCode.TIME_ALREADY_BOOKED);
        }
    }

    private void isOverlappingExcludingSelf(UUID tutorId,
                                            DayOfWeek dayOfWeek,
                                            LocalTime startTime,
                                            LocalTime endTime,
                                            UUID availabilitySlotId) {
        if (availabilitySlotRepository.existsOverlappingExcludingSelf(tutorId, dayOfWeek, startTime, endTime, availabilitySlotId)
        ) {
            throw new BusinessException(ErrorCode.TIME_ALREADY_BOOKED);
        }
    }

    private void validateAccess(UUID userId, AvailabilitySlot availabilitySlot) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        if (!availabilitySlot.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
