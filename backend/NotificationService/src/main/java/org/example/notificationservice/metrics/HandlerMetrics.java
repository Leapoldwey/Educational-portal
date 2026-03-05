package org.example.notificationservice.metrics;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HandlerMetrics {
    private final DynamicCounters dynamicCounters;

    public void incrementHandler(String eventType, String result) {
        Tags tags = Tags.of("event", eventType, "result", result);
        dynamicCounters.counter("notification.handler.processed_total", tags).increment();
    }
}