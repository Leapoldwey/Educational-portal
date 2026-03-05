package org.example.studentservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.core.audit.SavingAuditLog;
import org.example.core.student.CreateStudentProfileEvent;
import org.example.studentservice.entity.OutboxEvent;
import org.example.studentservice.repository.OutboxRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final ObjectMapper objectMapper;
    private final OutboxRepository outboxRepository;


    public void createProfileEvent(UUID studentId, UUID userId, String displayName, LocalDateTime createdAt) {
        CreateStudentProfileEvent event = new CreateStudentProfileEvent(
                UUID.randomUUID(),
                studentId,
                userId,
                displayName,
                createdAt
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "student",
                studentId,
                "student.created",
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
