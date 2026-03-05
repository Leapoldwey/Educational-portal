package org.example.scheduleservice.service;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.core.audit.SavingAuditLog;
import org.example.core.schedule.*;
import org.example.scheduleservice.entity.Booking;
import org.example.scheduleservice.entity.OutboxEvent;
import org.example.scheduleservice.repository.OutboxRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final ObjectMapper objectMapper;
    private final OutboxRepository outboxRepository;

    public void createBookingEvent(UUID bookingId, UUID studentId, UUID tutorId, LocalDateTime startAt) {
        CreatedBookingEvent event = new CreatedBookingEvent(
                UUID.randomUUID(),
                studentId,
                tutorId,
                bookingId,
                startAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "booking",
                bookingId,
                "schedule.created-booking",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void updateBookingEvent(UUID bookingId, UUID studentId, UUID tutorId,
                                   LocalDateTime startAt, LocalDateTime endAt) {
        UpdatedBookingEvent event = new UpdatedBookingEvent(
                UUID.randomUUID(),
                studentId,
                tutorId,
                bookingId,
                startAt,
                endAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "booking",
                bookingId,
                "schedule.updated-booking",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void confirmBookingEvent(UUID bookingId, UUID studentId, UUID tutorId, LocalDateTime startAt) {
        ConfirmedBookingEvent event = new ConfirmedBookingEvent(
                UUID.randomUUID(),
                studentId,
                tutorId,
                bookingId,
                startAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "booking",
                bookingId,
                "schedule.confirmed-booking",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void rejectBookingEvent(UUID bookingId, UUID studentId, UUID tutorId, LocalDateTime startAt) {
        RejectedBookingEvent event = new RejectedBookingEvent(
                UUID.randomUUID(),
                studentId,
                tutorId,
                bookingId,
                startAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "booking",
                bookingId,
                "schedule.rejected-booking",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void cancelBookingEvent(UUID bookingId, UUID studentId, UUID tutorId, LocalDateTime startAt) {
        CanceledBookingEvent event = new CanceledBookingEvent(
                UUID.randomUUID(),
                studentId,
                tutorId,
                bookingId,
                startAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "booking",
                bookingId,
                "schedule.canceled-booking",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void completedBookingEvent(List<Booking> bookings) {
        List<OutboxEvent> events = bookings.stream()
                .map(b -> {
                    CompletedBookingEvent event = new CompletedBookingEvent(
                            UUID.randomUUID(),
                            b.getStudentId(),
                            b.getTutorId(),
                            b.getId(),
                            b.getStartTime(),
                            b.getEndTime()
                    );

                    return new OutboxEvent(
                            UUID.randomUUID(),
                            "booking",
                            b.getId(),
                            "schedule.completed-booking",
                            toPayload(event),
                            LocalDateTime.now()
                    );
                })
                .toList();

        outboxRepository.saveAll(events);
    }

    public void saveAudit(SavingAuditLog savingAuditLog) {
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setAggregateType("audit");
        event.setEventType(savingAuditLog.entityType());
        event.setAggregateId(savingAuditLog.auditId());
        event.setPayload(toPayload(savingAuditLog));
        event.setSentAt(LocalDateTime.now());

        outboxRepository.save(event);
    }

    private Map<String, Object> toPayload(Object event) {
        return objectMapper.convertValue(event, new TypeReference<Map<String, Object>>() {});
    }
}
