package org.example.scheduleservice.dto.studentReminder;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreatingStudentReminder(@JsonProperty("start_time")
                                      @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                      LocalDateTime startTime,
                                      @JsonProperty("end_time")
                                      @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                      LocalDateTime endTime,
                                      @Size(max = 100, message = "title must be 0-100 characters")
                                      String title,
                                      @Size(max = 2000, message = "note must be 0-2000 characters")
                                      String note) { }
