package org.example.tutorservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.core.audit.SavingAuditLog;
import org.example.core.tutor.ActivatedTutorProfile;
import org.example.core.tutor.CreatedTutorProfileEvent;
import org.example.core.tutor.DeletedTutorProfileEvent;
import org.example.core.tutor.UpdatedTutorProfileEvent;
import org.example.tutorservice.entity.OutboxEvent;
import org.example.tutorservice.repository.OutboxRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final ObjectMapper objectMapper;
    private final OutboxRepository outboxRepository;

    public void createProfileEvent(UUID tutorId, UUID userId, String displayName, LocalDateTime createdAt) {
        CreatedTutorProfileEvent event = new CreatedTutorProfileEvent(
                UUID.randomUUID(),
                tutorId,
                userId,
                displayName,
                createdAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "tutor",
                tutorId,
                "tutor.created",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void updateProfileEvent(UUID tutorId, UUID userId, String displayName, LocalDateTime createdAt) {
        UpdatedTutorProfileEvent event = new UpdatedTutorProfileEvent(
                UUID.randomUUID(),
                tutorId,
                userId,
                displayName,
                createdAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "tutor",
                tutorId,
                "tutor.updated",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void deleteProfileEvent(UUID tutorId) {
        DeletedTutorProfileEvent event = new DeletedTutorProfileEvent(
                UUID.randomUUID(),
                tutorId
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "tutor",
                tutorId,
                "tutor.deleted",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void activateProfileEvent(UUID tutorId, UUID userId, String displayName, LocalDateTime activatedAt) {
        ActivatedTutorProfile event = new ActivatedTutorProfile(
                UUID.randomUUID(),
                tutorId,
                userId,
                displayName,
                activatedAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "tutor",
                tutorId,
                "tutor.activated",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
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
