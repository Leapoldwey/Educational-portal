package org.example.notificationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.apache.kafka.common.requests.DeleteAclsResponse.log;

@Component
@RequiredArgsConstructor
public class NotificationDispatcher {
    private final NotificationPreferenceService notificationPreferenceService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Executor notificationDispatcherExecutor;

    @Value("${retry.max-attempts}")
    private int maxAttempts;
    @Value("${notification.delivery.topic:notification.delivery}")
    private String DELIVERY_TOPIC;

    public void dispatch(Notification notification) {
        Set<NotificationChannel> channels = resolveChannels(notification);

        for (NotificationChannel nChannel : channels) {
            CompletableFuture.runAsync(() ->
                    publishDeliveryCommand(notification.getId(), nChannel), notificationDispatcherExecutor
            );
        }
    }

    private void publishDeliveryCommand(UUID notificationId, NotificationChannel channel) {
        DeliveryCommand command = new DeliveryCommand(notificationId, channel.name(), 1);
        kafkaTemplate.send(DELIVERY_TOPIC, notificationId.toString(), command)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("failed to send delivery command for notification {} channel {}: {}",
                                notificationId, channel, ex.getMessage()
                        );
                    } else {
                        log.info("published delivery command for notification {} channel {}", notificationId, channel);
                    }
                });
    }

    private Set<NotificationChannel> resolveChannels(Notification notification) {
        Map<NotificationChannel, Boolean> channelsMap = Optional.ofNullable(
                        notificationPreferenceService.findByUserId(notification.getUserId()))
                .map(NotificationPreferenceDto::channelsEnabled)
                .orElse(Collections.emptyMap());

        Set<NotificationChannel> result = new LinkedHashSet<>();

        channelsMap.forEach((channel, enabled) -> {
            if (Boolean.TRUE.equals(enabled)) {
                result.add(channel);
            }
        });

        if (result.isEmpty()) {
            result.add(NotificationChannel.IN_APP);
        }

        return result;
    }
}
