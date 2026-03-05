package org.example.scheduleservice.service;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.entity.Booking;
import org.example.scheduleservice.enums.BookingStatus;
import org.example.scheduleservice.enums.SlotInstanceStatus;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.BookingRepository;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingCompletionService {
    private final DynamicCounters counters;
    private final OutboxPublisher outboxPublisher;
    private final BookingRepository bookingRepository;
    private final SlotInstanceRepository slotInstanceRepository;

    private static final Duration GRACE = Duration.ofMinutes(5);
    private static final int PAGE_SIZE = 500;

    @Transactional
    public void markCompleted() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime cutoff = now.minus(GRACE);

        Pageable pageRequest = PageRequest.of(0, PAGE_SIZE);
        Page<Booking> page;

        do {
            page = bookingRepository.findAllByStatusAndEndTimeBefore(BookingStatus.CONFIRMED, cutoff, pageRequest);
            if (!page.hasContent()) {
                break;
            }

            List<Booking> bookings = page.getContent();
            List<UUID> bookingIds = bookings.stream().map(Booking::getId).toList();
            List<UUID> slotInstanceIds = bookings.stream()
                    .map(Booking::getSlotInstanceId)
                    .filter(Objects::nonNull)
                    .toList();

            int updated = bookingRepository.updateStatusBatch(bookingIds, BookingStatus.COMPLETED);

            if (!slotInstanceIds.isEmpty()) {
                slotInstanceRepository.updateStatusBatch(slotInstanceIds, SlotInstanceStatus.EXPIRED);
            }

            if (updated > 0) {
                outboxPublisher.completedBookingEvent(bookings);
            }

            counters.counter("schedule.service.booking.processed_total",
                    Tags.of("entity","booking","operation","completed")).increment(bookingIds.size());

        } while (page.hasContent());
    }
}
