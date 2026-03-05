package org.example.scheduleservice.service;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.aop.Auditable;
import org.example.scheduleservice.repository.OutboxRepository;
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
    public void cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retentionDays);

        outboxRepository.deleteOlderThan(threshold);
    }
}
