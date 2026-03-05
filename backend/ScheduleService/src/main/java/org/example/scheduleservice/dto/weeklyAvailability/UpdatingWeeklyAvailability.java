package org.example.scheduleservice.dto.weeklyAvailability;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;

import java.util.List;

public record UpdatingWeeklyAvailability(@JsonProperty("time_slots") List<UpdatingWeeklyTimeSlot> timeSlots) { }
