package org.example.scheduleservice.dto.studentReminder;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreatedStudentReminder(UUID id,
                                     @JsonProperty("student_id")
                                     UUID studentId,
                                     @JsonProperty("start_time")
                                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                     LocalDateTime startTime,
                                     @JsonProperty("end_time")
                                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                     LocalDateTime endTime,
                                     String title,
                                     String note) { }
