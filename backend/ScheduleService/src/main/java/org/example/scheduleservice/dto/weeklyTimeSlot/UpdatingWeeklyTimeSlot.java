package org.example.scheduleservice.dto.weeklyTimeSlot;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

public record UpdatingWeeklyTimeSlot(UUID id,
                                     @JsonProperty("day_of_week")
                                     DayOfWeek dayOfWeek,
                                     @JsonProperty("start_time")
                                     LocalTime startTime,
                                     @JsonProperty("end_time")
                                     LocalTime endTime) { }