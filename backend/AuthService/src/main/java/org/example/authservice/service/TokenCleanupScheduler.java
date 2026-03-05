package org.example.authservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final TokenCleanupService cleanupService;

    @Scheduled(cron = "${app.tokens.cleanup.cron:0 0 * * * *}")
    public void scheduledCleanup() {
        cleanupService.cleanup();
    }
}
