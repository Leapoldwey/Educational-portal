package org.example.scheduleservice.dto.weeklyTimeSlot;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record CreatingWeeklyTimeSlot(@JsonProperty("day_of_week")
                                     DayOfWeek dayOfWeek,
                                     @JsonProperty("start_time")
                                     LocalTime startTime,
                                     @JsonProperty("end_time")
                                     LocalTime endTime) { }
