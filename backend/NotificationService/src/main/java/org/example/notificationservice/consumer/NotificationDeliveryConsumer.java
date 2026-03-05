package org.example.notificationservice.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.service.NotificationService;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDeliveryConsumer {
    private final NotificationService notificationService;

    @KafkaListener(topics = "notification.delivery",
            groupId = "notification", containerFactory = "jsonKafkaListenerContainerFactory")
    public void onMessage(DeliveryCommand command) {
        try {
            notificationService.sendNotification(command);
        } catch (RecoverableDataAccessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("unhandled error sending notification {}", command.notificationId(), ex);
            throw ex;
        }
    }
}
