package org.example.videointegrationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.repository.VideoMeetingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class MeetingsCleanupService {
    private final VideoMeetingRepository meetingRepository;

    @Value("${app.outbox.retention-days:60}")
    private long retentionDays;

    @Transactional
    public void cleanup() {
        Instant threshold = Instant.now().minus(retentionDays, ChronoUnit.DAYS);

        meetingRepository.deleteByCreatedAtBefore(threshold);
    }
}
