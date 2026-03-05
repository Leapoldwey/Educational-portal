package org.example.notificationservice.service;

import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;

public interface DeliveryChannel {
    NotificationChannel channel();
    DeliveryResult send(Notification notification);
}
