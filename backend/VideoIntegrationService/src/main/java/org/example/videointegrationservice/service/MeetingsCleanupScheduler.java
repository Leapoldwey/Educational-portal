package org.example.videointegrationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.aop.Auditable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MeetingsCleanupScheduler {
    private final MeetingsCleanupService cleanupService;

    @Scheduled(cron = "${app.outbox.cleanup.cron:0 0 2 * * *}")
    @Auditable(action = "CLEANUP_MEETINGS", entityType = "VideoMeeting")
    public void scheduledCleanup() {
        cleanupService.cleanup();
    }
}
