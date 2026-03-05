package org.example.notificationservice.service.registry;

import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.service.DeliveryChannel;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ChannelRegistry {
    private final Map<NotificationChannel, DeliveryChannel> channels;

    public ChannelRegistry(List<DeliveryChannel> channels) {
        this.channels = channels.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(
                                DeliveryChannel::channel,
                                Function.identity(),
                                (existing, replacement) -> {
                                    throw new BusinessException(
                                            ErrorCode.DUPLICATE_HANDLER_FOR_EVENT,
                                            existing.channel(),
                                            existing.getClass().getName(),
                                            replacement.getClass().getName());
                                }
                        ),
                        Map::copyOf
                ));
    }

    public DeliveryChannel get(NotificationChannel notificationChannel) {
        return channels.get(notificationChannel);
    }
}
