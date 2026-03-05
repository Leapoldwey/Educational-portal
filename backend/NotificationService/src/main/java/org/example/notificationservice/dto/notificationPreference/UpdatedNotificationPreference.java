package org.example.notificationservice.dto.notificationPreference;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.notificationservice.enums.NotificationChannel;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record UpdatedNotificationPreference(@JsonProperty("user_id")
                                            UUID userId,
                                            @JsonProperty("channels_enabled")
                                            Map<NotificationChannel, Boolean> channelsEnabled,
                                            Map<String, String> rules,
                                            @JsonProperty("updated_at")
                                            Instant updatedAt) { }
