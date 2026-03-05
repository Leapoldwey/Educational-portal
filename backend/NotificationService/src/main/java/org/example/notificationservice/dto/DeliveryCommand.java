package org.example.notificationservice.dto;

import java.util.UUID;

public record DeliveryCommand(UUID notificationId,
                              String channel,
                              int attempt) { }
