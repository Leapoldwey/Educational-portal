package org.example.notificationservice.service;

import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.dto.NotificationCreated;
import org.example.notificationservice.dto.notification.NotificationDto;
import org.example.notificationservice.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationService {
    NotificationCreated createAndDispatch(Notification notification);

    void sendNotification(DeliveryCommand command);

    Page<NotificationDto> findAllByUserId(UUID userId, Pageable pageable);

    NotificationDto findById(UUID userId, UUID notificationId);

    void readNotification(UUID userId, UUID notificationId);
}
