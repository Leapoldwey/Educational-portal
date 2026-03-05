package org.example.supportservice.dto.ticket;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.supportservice.enums.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public record TicketDto(UUID id,
                        @JsonProperty("user_id")
                        UUID userId,
                        @JsonProperty("assigned_to_id")
                        UUID assignedToId,
                        String subject,
                        TicketStatus status,
                        @JsonProperty("created_at")
                        Instant createdAt,
                        @JsonProperty("updated_at")
                        Instant updatedAt,
                        @JsonProperty("closed_at")
                        Instant closedAt) { }
