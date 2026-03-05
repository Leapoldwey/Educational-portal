package org.example.notificationservice.consumer;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.service.EventProcessingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatNotificationConsumer {
    private final EventProcessingService eventProcessingService;

    @KafkaListener(topics = "message.events", groupId = "users", containerFactory = "stringKafkaListenerContainerFactory")
    public void handleMessage(@Payload String payload,
                       @Header("event_type") String eventType) {
        eventProcessingService.processEvent(payload, eventType);
    }

    @KafkaListener(topics = "conversation.events", groupId = "users", containerFactory = "stringKafkaListenerContainerFactory")
    public void handleConversation(@Payload String payload,
                       @Header("event_type") String eventType) {
        eventProcessingService.processEvent(payload, eventType);
    }

    @KafkaListener(topics = "conversation-participant.events", groupId = "users", containerFactory = "stringKafkaListenerContainerFactory")
    public void handleConversationParticipant(@Payload String payload,
                       @Header("event_type") String eventType) {
        eventProcessingService.processEvent(payload, eventType);
    }
}
