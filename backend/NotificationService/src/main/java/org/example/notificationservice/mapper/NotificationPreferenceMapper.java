package org.example.notificationservice.mapper;

import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;
import org.example.notificationservice.entity.NotificationPreference;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface NotificationPreferenceMapper {
    NotificationPreference toEntity(UpdatingNotificationPreference notificationPreference);

    NotificationPreferenceDto toDto(NotificationPreference notificationPreference);

    UpdatedNotificationPreference toUpdatedDto(NotificationPreference notificationPreference);

    void updateFromDto(UpdatingNotificationPreference updatingNotificationPreference,
                  @MappingTarget NotificationPreference notificationPreference);
}
