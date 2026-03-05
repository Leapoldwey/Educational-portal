package org.example.notificationservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.service.registry.EventHandlerRegistry;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventProcessingService {
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final EventHandlerRegistry eventHandlerRegistry;

    public void processEvent(String payload, String eventType) {
        EventHandler<?> eventHandler = eventHandlerRegistry.get(eventType)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_HANDLER_NOT_FOUND));

        Class<?> clazz = eventHandler.eventClass();
        try {
            Object event = deserializePossiblyWrapped(payload, clazz);
            @SuppressWarnings("unchecked")
            EventHandler<Object> handler = (EventHandler<Object>) eventHandler;
            List<Notification> notifications = handler.handle(event);
            notifications.forEach(notificationService::createAndDispatch);
        } catch (JsonProcessingException ex) {
            throw new RuntimeException("Unable to deserialize event payload", ex);
        }
    }

    private <T> T deserializePossiblyWrapped(String payload, Class<T> clazz) throws JsonProcessingException {
        String current = payload;
        JsonProcessingException last = null;
        for (int i = 0; i < 5; i++) {
            try {
                return objectMapper.readValue(current, clazz);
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