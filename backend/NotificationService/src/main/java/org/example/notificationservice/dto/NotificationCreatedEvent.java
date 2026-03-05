package org.example.notificationservice.dto;

import java.util.UUID;

public record NotificationCreatedEvent(UUID notificationId) {
}
