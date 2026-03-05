package org.example.scheduleservice.dto.booking;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.enums.BookingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record BookingDto(UUID id,
                         @JsonProperty("tutor_id")
                         UUID tutorId,
                         @JsonProperty("student_id")
                         UUID studentId,
                         @JsonProperty("meeting_url")
                         String meetingUrl,
                         @JsonProperty("start_time")
                         @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                         LocalDateTime startTime,
                         @JsonProperty("end_time")
                         @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                         LocalDateTime endTime,
                         BookingStatus status) { }