package org.example.notificationservice.service.registry;

import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.service.EventHandler;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class EventHandlerRegistry {
    private final Map<String, EventHandler<?>> handlers;

    public EventHandlerRegistry(List<EventHandler<?>> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(
                                e -> e.eventType().getCode(),
                                Function.identity(),
                                (existing, replacement) -> {
                                    throw new BusinessException(
                                            ErrorCode.DUPLICATE_HANDLER_FOR_EVENT,
                                            existing.eventType(),
                                            existing.getClass().getName(),
                                            replacement.getClass().getName());
                                }
                        ),
                        Map::copyOf
                ));
    }

    public Optional<EventHandler<?>> get(String eventType) {
        return Optional.ofNullable(handlers.get(eventType));
    }
}
