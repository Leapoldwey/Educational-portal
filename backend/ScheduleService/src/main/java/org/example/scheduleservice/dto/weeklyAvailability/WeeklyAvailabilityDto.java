package org.example.scheduleservice.dto.weeklyAvailability;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.scheduleservice.dto.weeklyTimeSlot.WeeklyTimeSlotDto;

import java.util.List;
import java.util.UUID;

public record WeeklyAvailabilityDto(UUID id,
                                    @JsonProperty("tutor_id")
                                    UUID tutorId,
                                    @JsonProperty("time_slots")
                                    List<WeeklyTimeSlotDto> timeSlots) { }
