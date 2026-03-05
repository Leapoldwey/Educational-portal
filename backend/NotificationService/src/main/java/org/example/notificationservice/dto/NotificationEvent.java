package org.example.notificationservice.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record NotificationEvent(String eventId,
                                String eventType,
                                UUID actorId,
                                UUID targetUserId,
                                Map<String, Object> payload,
                                Instant occurredAt) { }
