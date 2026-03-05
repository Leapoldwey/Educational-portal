package org.example.videointegrationservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.dto.CreateVideoMeetingRequest;
import org.example.videointegrationservice.dto.VideoMeetingResponse;
import org.example.videointegrationservice.service.VideoMeetingServiceImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/videos")
@Tag(name = "Видеоконференции", description = "Создание и удаление встреч (внутренний API)")
public class VideoIntegrationController {
    private final VideoMeetingServiceImpl service;

    @PostMapping("/meetings")
    public ResponseEntity<VideoMeetingResponse> createMeeting(
            @RequestBody CreateVideoMeetingRequest request
    ) {
        return new ResponseEntity<>(service.createMeeting(request), HttpStatus.CREATED);
    }

    @DeleteMapping("/meetings/{bookingId}")
    public ResponseEntity<Void> deleteMeeting(@PathVariable UUID bookingId) {
        service.deleteMeeting(bookingId);

        return ResponseEntity.noContent().build();
    }
}
