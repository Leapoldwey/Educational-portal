package org.example.notificationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.enums.NotificationStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record NotificationCreated(UUID id,
                                  @JsonProperty("user_id")
                                     UUID userId,
                                  String title,
                                  String body,
                                  @JsonProperty("primary_channel")
                                     NotificationChannel primaryChannel,
                                  Map<String, String> metadata,
                                  NotificationStatus status,
                                  Integer priority,
                                  @JsonProperty("created_at")
                                     Instant createdAt,
                                  @JsonProperty("updated_at")
                                     Instant updatedAt,
                                  boolean read,
                                  @JsonProperty("source_event_type")
                                     String sourceEventType,
                                  @JsonProperty("source_event_id")
                                     UUID sourceEventId,
                                  @JsonProperty("expires_at")
                                     Instant expiresAt) { }
