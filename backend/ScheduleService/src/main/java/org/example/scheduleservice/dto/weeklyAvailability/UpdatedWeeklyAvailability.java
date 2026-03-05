package org.example.scheduleservice.dto.weeklyAvailability;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;

import java.util.List;
import java.util.UUID;

public record UpdatedWeeklyAvailability(UUID id,
                                        @JsonProperty("tutor_id")
                                        UUID tutorId,
                                        @JsonProperty("time_slots")
                                        List<UpdatedWeeklyTimeSlot> timeSlots) { }