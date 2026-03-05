package org.example.videointegrationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.aop.Auditable;
import org.example.videointegrationservice.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OutboxCleanupService {
    private final OutboxEventRepository outboxRepository;

    @Value("${app.outbox.retention-days:7}")
    private long retentionDays;

    @Transactional
    @Auditable(action = "CLEANUP_OUTBOX", entityType = "OutboxEvent")
    public void cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retentionDays);

        outboxRepository.deleteOlderThan(threshold);
    }
}
