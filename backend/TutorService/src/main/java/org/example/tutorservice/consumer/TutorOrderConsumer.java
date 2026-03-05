package org.example.tutorservice.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.schedule.CompletedBookingEvent;
import org.example.tutorservice.service.OrderCounterService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TutorOrderConsumer {
    private final ObjectMapper objectMapper;
    private final OrderCounterService orderCounterService;

    @KafkaListener(topics = "booking.events", groupId = "tutor-orders",
            containerFactory = "tutorKafkaListenerContainerFactory")
    public void consume(@Payload String payload,
                        @Header("event_type") String eventType) throws JsonProcessingException {
        if (!eventType.equals("schedule.completed-booking")) {
            return;
        }

        CompletedBookingEvent event = deserializePossiblyWrapped(payload);
        orderCounterService.handleCompletedEvent(event, eventType);
    }

    private CompletedBookingEvent deserializePossiblyWrapped(String payload) throws JsonProcessingException {
        String current = payload;
        JsonProcessingException last = null;
        for (int i = 0; i < 5; i++) {
            try {
                return objectMapper.readValue(current, CompletedBookingEvent.class);
            } catch (JsonProcessingException e) {
                last = e;
                try {
                    current = objectMapper.readValue(current, String.class);
                } catch (JsonProcessingException inner) {
                    break;
                }
            }
        }
        throw last;
    }
}
