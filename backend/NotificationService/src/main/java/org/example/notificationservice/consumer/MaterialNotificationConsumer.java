    package org.example.notificationservice.consumer;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.service.EventProcessingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MaterialNotificationConsumer {
    private final EventProcessingService eventProcessingService;

    @KafkaListener(topics = "material-recipient.events", groupId = "users", containerFactory = "stringKafkaListenerContainerFactory")
    public void handle(@Payload String payload,
                       @Header("event_type") String eventType) {
        eventProcessingService.processEvent(payload, eventType);
    }
}
