package org.example.supportservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.supportservice.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record MessageDto(UUID id,
                         @JsonProperty("ticket_id")
                         UUID ticketId,
                         @JsonProperty("author_id")
                         UUID authorId,
                         @JsonProperty("author_role")
                         Role authorRole,
                         String content,
                         @JsonProperty("created_at")
                         Instant createdAt) { }