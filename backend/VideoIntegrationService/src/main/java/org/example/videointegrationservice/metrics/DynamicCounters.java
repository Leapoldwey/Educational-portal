package org.example.videointegrationservice.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DynamicCounters {
    private final MeterRegistry registry;
    private final ConcurrentMap<String, Counter> cache = new ConcurrentHashMap<>();

    public Counter counter(String metricName, Tags tags) {
        String key = metricName + "|" + tags.stream()
                .map(t -> t.getKey() + "=" + t.getValue())
                .collect(Collectors.joining("|"));

        return cache.computeIfAbsent(key, k ->
                Counter.builder(metricName)
                        .tags(tags)
                        .register(registry)
        );
    }
}