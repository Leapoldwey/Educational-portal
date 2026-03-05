package org.example.scheduleservice.service;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.scheduleservice.entity.AvailabilitySlot;
import org.example.scheduleservice.enums.SlotInstanceStatus;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.AvailabilitySlotRepository;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


@Slf4j
@Component
@RequiredArgsConstructor
public class SlotInstanceGenerator {
    private final RedissonClient redisson;
    private final DynamicCounters counters;
    private final SlotInstanceRepository slotInstanceRepository;
    private final SlotInstanceInsertHelper slotInstanceInsertHelper;
    private final AvailabilitySlotRepository availabilitySlotRepository;

    @Value("${slot-instance.materialize-days}")
    private int MATERIALIZE_DAYS;

    @Scheduled(cron = "0 0 2 * * *")
    public void materializeAllTutorsNextDays() {
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(MATERIALIZE_DAYS);
        List<AvailabilitySlot> slots = availabilitySlotRepository.findAllActive();
        for (AvailabilitySlot slot : slots) {
            generateForSlot(slot, start, end);
        }
    }

    public void generateForSlot(AvailabilitySlot slot, LocalDate start, LocalDate end) {
        LocalDate first = start.with(TemporalAdjusters.nextOrSame(slot.getDayOfWeek()));
        for (LocalDate date = first; !date.isAfter(end); date = date.plusWeeks(1)) {
            if (!slot.isActive()) {
                return;
            }

            if (!slot.getDayOfWeek().equals(date.getDayOfWeek())) {
                continue;
            }

            try {
                boolean created = slotInstanceInsertHelper.insertIfNotExists(
                        UUID.randomUUID(),
                        slot.getId(),
                        slot.getTutorId(),
                        date,
                        LocalDateTime.of(date, slot.getStartTime()),
                        LocalDateTime.of(date, slot.getEndTime()),
                        SlotInstanceStatus.AVAILABLE
                );

                if (created) {
                    counters.counter("schedule.service.slot-instance.processed_total",
                            Tags.of("entity","slot-instance","operation","created")).increment();
                }

            } catch (DataIntegrityViolationException ex) {
                log.error("Error creating slot instance for slot id {}", slot.getId(), ex);
            }
        }
    }

    public boolean generateForTutorIfNeeded(UUID tutorId, LocalDate start, LocalDate end) {
        Pageable firstItem = PageRequest.of(0, 1);
        boolean hasContent = slotInstanceRepository
                .findAvailableByTutorAndDateRange(tutorId, start, end, firstItem).hasContent();
        if (hasContent) {
            return false;
        }

        String lockName = "slot:gen:tutor:" + tutorId.toString();
        RLock lock = redisson.getLock(lockName);

        boolean locked = false;
        try {
            locked = lock.tryLock(500, TimeUnit.SECONDS.toMillis(2), TimeUnit.MILLISECONDS);
            if (!locked) {
                log.debug("Cannot acquire generation lock for tutor {}", tutorId);
                return false;
            }

            hasContent = slotInstanceRepository
                    .findAvailableByTutorAndDateRange(tutorId, start, end, firstItem).hasContent();
            if (hasContent) {
                log.debug("Generation skipped because another process already generated slots for tutor {}", tutorId);
                return false;
            }

            List<AvailabilitySlot> slots = availabilitySlotRepository.findAllActiveByTutorId(tutorId);
            if (slots.isEmpty()) {
                log.debug("No availability slots for tutor {}, nothing to generate", tutorId);
                return false;
            }

            log.info("Generating slot instances for tutor {} in range {}..{} for {} templates", tutorId, start, end, slots.size());

            for (AvailabilitySlot as : slots) {
                try {
                    generateForSlot(as, start, end);
                } catch (Exception ex) {
                    log.error("Failed to generate slot instances for availability {} tutor {}", as.getId(), tutorId, ex);
                }
            }

            return true;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while trying to acquire generation lock for tutor {}", tutorId, ie);
            return false;
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                try {
                    lock.unlock();
                } catch (Exception e) {
                    log.warn("Failed to unlock generation lock for tutor {}", tutorId, e);
                }
            }
        }
    }

    public void generateOnCreate(AvailabilitySlot slot) {
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(MATERIALIZE_DAYS);
        generateForSlot(slot, start, end);
    }

    public void regenerateOnUpdate(AvailabilitySlot slot) {
        slotInstanceInsertHelper.deleteAvailabilitySlotWithAvailable(slot.getId());

        if (slot.isActive()) {
            generateOnCreate(slot);
        }
    }
}
