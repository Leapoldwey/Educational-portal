package org.example.authservice.service;

import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.token.CleanupResult;
import org.example.authservice.repository.OutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OutboxCleanupService {
    private final OutboxRepository outboxRepository;

    @Value("${app.outbox.retention-days:7}")
    private long retentionDays;

    @Transactional
    @Auditable(action = "CLEANUP_OUTBOX", entityType = "OutboxEvent")
    public CleanupResult cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retentionDays);

        int deleted = outboxRepository.deleteOlderThan(threshold);

        return new CleanupResult(deleted, 0);
    }
}
