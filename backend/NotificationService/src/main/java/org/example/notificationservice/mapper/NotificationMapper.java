package org.example.notificationservice.mapper;

import org.example.notificationservice.dto.NotificationCreated;
import org.example.notificationservice.dto.notification.NotificationDto;
import org.example.notificationservice.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {
    NotificationCreated toCreatedDto(Notification notification);

    NotificationDto toDto(Notification notification);
}
