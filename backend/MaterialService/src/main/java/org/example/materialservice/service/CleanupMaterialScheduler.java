package org.example.materialservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CleanupMaterialScheduler {
    private final CleanupMaterialService cleanupService;

    @Scheduled(cron = "${app.outbox.cleanup.cron:0 0 2 30 * *}")
    public void scheduledCleanup() {
        cleanupService.cleanup();
    }
}
