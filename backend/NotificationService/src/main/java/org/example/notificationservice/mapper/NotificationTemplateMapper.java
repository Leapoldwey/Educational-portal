package org.example.notificationservice.mapper;

import org.example.notificationservice.dto.notificationTemplate.*;
import org.example.notificationservice.entity.NotificationTemplate;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface NotificationTemplateMapper {
    NotificationTemplate toEntity(CreatingNotificationTemplate creatingNotificationTemplate);

    NotificationTemplateDto toDto(NotificationTemplate notificationTemplate);

    CreatedNotificationTemplate toCreatedDto(NotificationTemplate notificationTemplate);

    UpdatedNotificationTemplate toUpdatedDto(NotificationTemplate notificationTemplate);

    void updateFromDto(UpdatingNotificationTemplate updatingNotificationTemplate,
                       @MappingTarget NotificationTemplate notificationTemplate);

}
