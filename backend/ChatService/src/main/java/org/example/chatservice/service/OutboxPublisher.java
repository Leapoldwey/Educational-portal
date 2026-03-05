package org.example.chatservice.service;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.chatservice.entity.OutboxEvent;
import org.example.chatservice.repository.OutboxRepository;
import org.example.core.audit.SavingAuditLog;
import org.example.core.chat.AddedParticipantEvent;
import org.example.core.chat.CreatedConversationEvent;
import org.example.core.chat.SentMessageEvent;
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

    public void saveMessage(UUID fromUserId, UUID messageId, String senderDisplayName, List<UUID> participants) {
        SentMessageEvent event = new SentMessageEvent(
                UUID.randomUUID(),
                fromUserId,
                messageId,
                senderDisplayName,
                participants
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "message",
                messageId,
                "chat.sent-message",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void createConversationEvent(UUID fromUserId, UUID conversationId,
                                        String senderDisplayName, List<UUID> participants) {
        CreatedConversationEvent event = new CreatedConversationEvent(
                UUID.randomUUID(),
                fromUserId,
                conversationId,
                senderDisplayName,
                participants
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "conversation",
                conversationId,
                "chat.created-conversation",
                toPayload(event),
                LocalDateTime.now()
        );

        outboxRepository.save(outboxEvent);
    }

    public void addParticipantEvent(UUID fromUserId, UUID conversationId,
                                    String senderDisplayName, List<UUID> participants) {
        AddedParticipantEvent event = new AddedParticipantEvent(
                UUID.randomUUID(),
                fromUserId,
                conversationId,
                senderDisplayName,
                participants
        );

        OutboxEvent outboxEvent = new OutboxEvent(
                UUID.randomUUID(),
                "conversation-participant",
                conversationId,
                "chat.added-participant",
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
