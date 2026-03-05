package org.example.videointegrationservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateVideoMeetingRequest(UUID bookingId,
                                        String topic,
                                        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                        LocalDateTime startTime,
                                        int durationMinutes) { }
