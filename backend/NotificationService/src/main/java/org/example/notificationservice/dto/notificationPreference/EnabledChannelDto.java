package org.example.notificationservice.dto.notificationPreference;

import org.example.notificationservice.enums.NotificationChannel;

public record EnabledChannelDto(NotificationChannel channel, boolean enabled) {
}
