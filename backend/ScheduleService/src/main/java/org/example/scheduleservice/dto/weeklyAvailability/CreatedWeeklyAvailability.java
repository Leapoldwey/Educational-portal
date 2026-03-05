package org.example.scheduleservice.dto.weeklyAvailability;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.dto.weeklyTimeSlot.CreatedWeeklyTimeSlot;

import java.util.List;
import java.util.UUID;

public record CreatedWeeklyAvailability(UUID id,
                                        @JsonProperty("tutor_id")
                                        UUID tutorId,
                                        @JsonProperty("time_slots")
                                        List<CreatedWeeklyTimeSlot> timeSlots) { }

