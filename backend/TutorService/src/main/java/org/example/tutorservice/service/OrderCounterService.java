package org.example.tutorservice.service;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.schedule.CompletedBookingEvent;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.TutorEventsProcessedEventRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCounterService {
    private final DynamicCounters counters;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorEventsProcessedEventRepository processedEventRepository;

    @Transactional
    public void handleCompletedEvent(CompletedBookingEvent event, String eventType) {
        boolean inserted = processedEventRepository.insertIfNotExists(
                UUID.randomUUID(),
                eventType,
                event.id());
        if (!inserted) {
            return;
        }

        try {
            int updated = tutorProfileRepository.updateTutorOrders(event.tutorId());
            if (updated == 0) {
                log.info("tutor orders update failed");
            }
        } catch (Exception e) {
            log.error(e.getMessage());
        }


        counters.counter("tutor.service.tutor-orders.processed_total",
                Tags.of("entity", "tutor-profile",
                        "operation", "booking.completed")
        ).increment();
    }
}
