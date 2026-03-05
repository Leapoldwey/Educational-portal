package org.example.videointegrationservice.repository;

import org.example.videointegrationservice.entity.VideoMeeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface VideoMeetingRepository extends JpaRepository<VideoMeeting, UUID> {
    Optional<VideoMeeting> findByBookingId(UUID bookId);

    void deleteByCreatedAtBefore(Instant threshold);
}
