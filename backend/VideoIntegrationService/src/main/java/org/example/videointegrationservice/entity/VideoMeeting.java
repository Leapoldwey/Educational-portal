package org.example.videointegrationservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.videointegrationservice.enums.MeetingStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "video_meetings")
public class VideoMeeting {
    @Id
    private UUID id;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(length = 50)
    private String provider;

    @Column(name = "external_meeting_id", length = 100)
    private String externalMeetingId;

    @Column(name = "join_url", columnDefinition = "text")
    private String joinUrl;

    @Column(name = "start_url", columnDefinition = "text")
    private String startUrl;

    @Column(length = 50)
    @Enumerated(EnumType.STRING)
    private MeetingStatus status;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
