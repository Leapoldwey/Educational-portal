package org.example.scheduleservice.dto.studentReminder;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record StudentReminderDto(UUID id,
                                 @JsonProperty("student_id")
                                 UUID studentId,
                                 @JsonProperty("start_time")
                                 @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                 LocalDateTime startTime,
                                 @JsonProperty("end_time")
                                 @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                 LocalDateTime endTime,
                                 @Size(max = 100, message = "title must be 0-32 characters")
                                 String title,
                                 @Size(max = 2000, message = "note must be 0-32 characters")
                                 String note) { }