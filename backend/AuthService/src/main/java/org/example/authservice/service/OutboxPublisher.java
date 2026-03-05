package org.example.authservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.entity.OutboxEvent;
import org.example.authservice.repository.OutboxRepository;
import org.example.core.audit.SavingAuditLog;
import org.example.core.auth.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final ObjectMapper objectMapper;
    private final CryptoService cryptoService;
    private final OutboxRepository outboxRepository;

    @Value("${keys.notification.keyId.:notification}")
    private String notificationKeyId;

    public void publishTokenEvent(TokenCreationResult token,
                                  UUID userId,
                                  String email,
                                  String action,
                                  String tokenType,
                                  String eventType) {
        String encryptedPlain = cryptoService.encryptForRecipient(notificationKeyId, token.plain());

        TokenRequestedEvent event = new TokenRequestedEvent(
                UUID.randomUUID(),
                token.tokenId(),
                userId,
                email,
                action,
                tokenType,
                token.expiresAt(),
                encryptedPlain,
                notificationKeyId
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(token.tokenId());
        out.setEventType(eventType);
        out.setPayload(toPayload(event));
        out.setSentAt(LocalDateTime.now());

        outboxRepository.save(out);
    }

    public void publishEnableUserEvent(UUID userId, String email, LocalDateTime enabledAt) {
        UserEnabledEvent event = new UserEnabledEvent(
                UUID.randomUUID(),
                userId,
                email,
                enabledAt
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(userId);
        out.setEventType("auth.enabled");
        out.setPayload(toPayload(event));
        out.setSentAt(LocalDateTime.now());

        outboxRepository.save(out);
    }

    public void changePassEvent(UUID userId, String email, LocalDateTime changedAt) {
        PasswordChangedEvent event = new PasswordChangedEvent(
                UUID.randomUUID(),
                userId,
                email,
                changedAt
        );

        Map<String, Object> payload =
                objectMapper.convertValue(event, new TypeReference<Map<String, Object>>() {});

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(userId);
        out.setEventType("auth.changed-pass");
        out.setSentAt(LocalDateTime.now());
        out.setPayload(payload);

        outboxRepository.save(out);
    }

    public void confirmEmailVerifEvent(UUID userId, String email, LocalDateTime confirmedAt) {
        ConfirmedEmailEvent event = new ConfirmedEmailEvent(
                UUID.randomUUID(),
                userId,
                email,
                confirmedAt
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(userId);
        out.setEventType("auth.confirmed-email");
        out.setPayload(toPayload(event));
        out.setSentAt(LocalDateTime.now());

        outboxRepository.save(out);
    }

    public void confirmEmailChangeEvent(UUID userId, String email, LocalDateTime confirmedAt) {
        ConfirmedEmailChangeEvent event = new ConfirmedEmailChangeEvent(
                UUID.randomUUID(),
                userId,
                email,
                confirmedAt
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(userId);
        out.setEventType("auth.confirmed-email-chang");
        out.setPayload(toPayload(event));
        out.setSentAt(LocalDateTime.now());

        outboxRepository.save(out);
    }

    public void confirmPassResetEvent(UUID userId, String email, LocalDateTime confirmedAt) {
        ConfirmedPasswordResetEvent event = new ConfirmedPasswordResetEvent(
                UUID.randomUUID(),
                userId,
                email,
                confirmedAt
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID());
        out.setAggregateType("user");
        out.setAggregateId(userId);
        out.setEventType("auth.confirmed-pass-reset");
        out.setPayload(toPayload(event));
        out.setSentAt(LocalDateTime.now());

        outboxRepository.save(out);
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
