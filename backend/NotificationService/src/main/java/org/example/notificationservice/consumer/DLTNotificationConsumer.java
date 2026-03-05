package org.example.notificationservice.consumer;

import lombok.extern.slf4j.Slf4j;
import org.example.notificationservice.dto.DeliveryCommand;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DLTNotificationConsumer {
    @KafkaListener(topics = "notification.delivery-dlt", groupId = "dlt")
    public void onDlt(DeliveryCommand command,
                      @Header(KafkaHeaders.EXCEPTION_MESSAGE) String error) {
        log.error("Message moved to DLT: {}, reason={}", command, error);
    }
}
