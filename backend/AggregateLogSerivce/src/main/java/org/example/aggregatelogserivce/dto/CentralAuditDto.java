package org.example.aggregatelogserivce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

public record CentralAuditDto(UUID id,
                              @JsonProperty("audit_id")
                              UUID auditId,
                              @JsonProperty("actor_id")
                              UUID actorId,
                              String action,
                              @JsonProperty("entity_type")
                              String entityType,
                              @JsonProperty("created_at")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime createdAt,
                              boolean success) { }
