package org.example.videointegrationservice.service;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.aop.Auditable;
import org.example.videointegrationservice.dto.CreateVideoMeetingRequest;
import org.example.videointegrationservice.dto.VideoMeetingResponse;
import org.example.videointegrationservice.dto.ZoomMeetingResponse;
import org.example.videointegrationservice.entity.VideoMeeting;
import org.example.videointegrationservice.enums.MeetingStatus;
import org.example.videointegrationservice.exception.BusinessException;
import org.example.videointegrationservice.exception.ErrorCode;
import org.example.videointegrationservice.metrics.DynamicCounters;
import org.example.videointegrationservice.repository.VideoMeetingRepository;
import org.example.videointegrationservice.service.client.ZoomMeetingClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoMeetingServiceImpl {
    private final DynamicCounters counters;
    private final ZoomMeetingClient zoomMeetingClient;
    private final VideoMeetingRepository videoMeetingRepository;

    @Transactional
    @Auditable(action = "CREATED_MEETING", entityType = "VideoMeeting")
    public VideoMeetingResponse createMeeting(CreateVideoMeetingRequest req) {

        ZoomMeetingResponse zoomResponse =
                zoomMeetingClient.createMeeting(
                        req.topic(),
                        req.startTime(),
                        req.durationMinutes()
                );

        VideoMeeting entity = new VideoMeeting();
        entity.setId(UUID.randomUUID());
        entity.setBookingId(req.bookingId());
        entity.setProvider("ZOOM");
        entity.setExternalMeetingId(zoomResponse.id());
        entity.setJoinUrl(zoomResponse.joinUrl());
        entity.setStartUrl(zoomResponse.startUrl());
        entity.setStatus(MeetingStatus.CREATED);
        entity.setCreatedAt(Instant.now());

        videoMeetingRepository.save(entity);

        counters.counter(
                "video.service.booking.processed_total",
                Tags.of("entity", "meeting",
                        "operation", "created")
        ).increment();

        return new VideoMeetingResponse(
                zoomResponse.joinUrl()
        );
    }

    @Transactional
    @Auditable(action = "DELETED_MEETING", entityType = "VideoMeeting")
    public void deleteMeeting(UUID bookingId) {
        VideoMeeting meeting = videoMeetingRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEETING_NOT_FOUND));

        zoomMeetingClient.deleteMeeting(meeting.getExternalMeetingId());

        meeting.setStatus(MeetingStatus.DELETED);
        meeting.setDeletedAt(Instant.now());

        counters.counter(
                "video.service.booking.processed_total",
                Tags.of("entity", "meeting",
                        "operation", "deleted")
        ).increment();

        videoMeetingRepository.save(meeting);
    }
}
