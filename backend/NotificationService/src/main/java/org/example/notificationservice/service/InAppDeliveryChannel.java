package org.example.notificationservice.service;

import io.micrometer.core.instrument.*;
import lombok.RequiredArgsConstructor;
import org.example.core.notification.WsNotificationEvent;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.utils.HtmlRenderUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class InAppDeliveryChannel implements DeliveryChannel {
    private final Timer sendTimer;
    private final DynamicCounters counters;
    private final MeterRegistry meterRegistry;
    private final DistributionSummary payloadSizeSummary;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.ws-notification}")
    private String topic;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public DeliveryResult send(Notification notification) {
        String body = HtmlRenderUtils.toPlainTextPreservingLinks(notification.getBody());
        payloadSizeSummary.record(body == null ? 0 : body.getBytes(StandardCharsets.UTF_8).length);

        System.out.println(body);

        Timer.Sample sample = Timer.start(meterRegistry);

        WsNotificationEvent event = new WsNotificationEvent(
                notification.getId(),
                notification.getUserId(),
                notification.getTitle(),
                body,
                notification.getCreatedAt(),
                notification.getMetadata()
        );
        try {
            kafkaTemplate.send(topic, notification.getUserId().toString(), event).get(3, TimeUnit.SECONDS);

            counters.counter(
                    "notification.send.count", Tags.of("channel", "in_app", "result", "success"))
                    .increment();
            sample.stop(sendTimer);
            return new DeliveryResult(true, false, "published", null, 1);
        } catch (Exception ex) {
            counters.counter(
                    "notification.send.count", Tags.of("channel", "in_app", "result", "failure"))
                    .increment();
            sample.stop(sendTimer);
            return new DeliveryResult(false, true, null, ex.getMessage(), 1);
        }
    }
}















