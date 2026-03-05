package org.example.notificationservice.service;

import org.example.notificationservice.dto.notificationPreference.EnabledChannelDto;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;

import java.util.List;
import java.util.UUID;

public interface NotificationPreferenceService {
    UpdatedNotificationPreference update(UUID userId,
                                         UpdatingNotificationPreference updatingNotificationPreference);

    NotificationPreferenceDto findByUserId(UUID userId);

    List<EnabledChannelDto> findEnabledChannels(UUID userId);
}
