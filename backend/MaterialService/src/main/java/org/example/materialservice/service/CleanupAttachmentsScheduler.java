package org.example.materialservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CleanupAttachmentsScheduler {
    private final CleanupAttachmentsService cleanupService;

    @Scheduled(cron = "${app.outbox.cleanup.cron:0 0 2 30 * *}")
    public void scheduledCleanup() {
        cleanupService.cleanup();
    }
}
