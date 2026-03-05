package org.example.videointegrationservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OutboxCleanupScheduler {
    private final OutboxCleanupService cleanupService;

    @Scheduled(cron = "${app.outbox.cleanup.cron:0 0 2 * * *}")
    public void scheduledCleanup() {
        cleanupService.cleanup();
    }
}
