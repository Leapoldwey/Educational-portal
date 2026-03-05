package org.example.scheduleservice.dto.slotInstance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record SlotInstanceDto(UUID id,
                              @JsonProperty("availability_slot_id")
                              UUID availabilitySlotId,
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy")
                              LocalDate date,
                              @JsonProperty("start_time")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime startTime,
                              @JsonProperty("end_time")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime endTime,
                              String status) { }
