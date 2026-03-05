package org.example.notificationservice.dto.notificationPreference;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.notificationservice.enums.NotificationChannel;

import java.util.Map;

public record UpdatingNotificationPreference(@JsonProperty("channels_enabled")
                                             Map<NotificationChannel, Boolean> channelsEnabled,
                                             Map<String, String> rules) { }
