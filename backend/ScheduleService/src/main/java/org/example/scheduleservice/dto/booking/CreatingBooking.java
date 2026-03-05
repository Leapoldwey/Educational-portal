package org.example.scheduleservice.dto.booking;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreatingBooking(@JsonProperty("start_time")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime startTime,
                              @JsonProperty("end_time")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime endTime,
                              @JsonProperty("counterparty_id")
                              UUID counterpartyId) {
}
