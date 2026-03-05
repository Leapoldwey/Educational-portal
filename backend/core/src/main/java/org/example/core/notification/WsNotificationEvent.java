package org.example.core.notification;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WsNotificationEvent(UUID notificationId,
                                  UUID userId,
                                  String title,
                                  String body,
                                  Instant createdAt,
                                  Map<String, String> metadata) { }