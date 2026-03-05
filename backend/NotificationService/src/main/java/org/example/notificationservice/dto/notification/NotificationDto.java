package org.example.notificationservice.dto.notification;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.notificationservice.enums.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record NotificationDto(UUID id,
                              @JsonProperty("user_id")
                              UUID userId,
                              String title,
                              String body,
                              NotificationStatus status,
                              @JsonProperty("created_at")
                              Instant createdAt) { }
