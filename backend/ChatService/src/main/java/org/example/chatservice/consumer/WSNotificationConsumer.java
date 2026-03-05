package org.example.chatservice.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.service.PresenceService;
import org.example.core.notification.WsNotificationEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WSNotificationConsumer {
    private final PresenceService presenceService;
    private final SimpMessagingTemplate messagingTemplate;

    @KafkaListener(topics = "ws.notifications", groupId = "chat-ws")
    public void onWsNotification(WsNotificationEvent event) {
        if (!presenceService.isUserOnline(event.userId())) {
            log.debug("user {} offline — skipped in-app notification", event.userId());
            return;
        }

        messagingTemplate.convertAndSendToUser(
                event.userId().toString(),
                "/queue/notifications",
                event);
    }
}
