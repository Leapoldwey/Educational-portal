package org.example.scheduleservice.dto.weeklyAvailability;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.dto.weeklyTimeSlot.CreatingWeeklyTimeSlot;

import java.util.List;

public record CreatingWeeklyAvailability(@JsonProperty("time_slots") List<CreatingWeeklyTimeSlot> timeSlots) { }
