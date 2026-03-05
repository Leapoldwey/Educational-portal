package org.example.notificationservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.notificationPreference.EnabledChannelDto;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;
import org.example.notificationservice.entity.NotificationPreference;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.mapper.NotificationPreferenceMapper;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationPreferenceRepository;
import org.example.notificationservice.service.NotificationPreferenceService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceServiceImpl implements NotificationPreferenceService {
    private final DynamicCounters counters;
    private final NotificationPreferenceMapper notificationPreferenceMapper;
    private final NotificationPreferenceRepository notificationPreferenceRepository;

    @Override
    public UpdatedNotificationPreference update(UUID userId,
                                                UpdatingNotificationPreference updatingNotificationPreference) {
        NotificationPreference notificationPreference = notificationPreferenceRepository.findByUserId(userId)
                .orElse(null);

        if (notificationPreference == null) {
            notificationPreference = notificationPreferenceMapper.toEntity(updatingNotificationPreference);
            notificationPreference.setUpdatedAt(Instant.now());
            notificationPreference.setUserId(userId);
        } else {
            notificationPreferenceMapper.updateFromDto(updatingNotificationPreference, notificationPreference);
            notificationPreference.setUpdatedAt(Instant.now());
        }

        notificationPreferenceRepository.save(notificationPreference);

        counters.counter("notification.preference.updated_total", Tags.empty()).increment();

        return notificationPreferenceMapper.toUpdatedDto(notificationPreference);
    }

    @Override
    public NotificationPreferenceDto findByUserId(UUID userId) {
        NotificationPreference notificationPreference = notificationPreferenceRepository.findByUserId(userId)
                .orElse(null);

        if (notificationPreference == null) {
            return new NotificationPreferenceDto(
                    userId,
                    Map.of(NotificationChannel.IN_APP, true, NotificationChannel.EMAIL, true),
                    Map.of(),
                    null
            );
        }

        return notificationPreferenceMapper.toDto(notificationPreference);
    }

    @Override
    public List<EnabledChannelDto> findEnabledChannels(UUID userId) {
        NotificationPreference notificationPreference = notificationPreferenceRepository.findByUserId(userId)
                .orElse(null);

        if (notificationPreference == null) {
            return List.of((new EnabledChannelDto(NotificationChannel.IN_APP, true)));
        } else {
            List<EnabledChannelDto> enabledChannelDtos = new ArrayList<>();

            Map<NotificationChannel, Boolean> channels = notificationPreference.getChannelsEnabled();
            channels.forEach((channel, enabled) -> {
                enabledChannelDtos.add(new EnabledChannelDto(channel, enabled));
            });

            return enabledChannelDtos;
        }
    }
}
