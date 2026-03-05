package org.example.scheduleservice.dto.availability;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record CreatingAvailabilitySlot(@JsonProperty("day_of_week")
                                       DayOfWeek dayOfWeek,
                                       @JsonProperty("start_time")
                                       @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
                                       LocalTime startTime,
                                       @JsonProperty("end_time")
                                       @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
                                       LocalTime endTime,
                                       boolean active) { }
