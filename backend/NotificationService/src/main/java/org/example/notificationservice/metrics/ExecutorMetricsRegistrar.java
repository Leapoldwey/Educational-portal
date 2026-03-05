package org.example.notificationservice.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadPoolExecutor;

@Component
@RequiredArgsConstructor
public class ExecutorMetricsRegistrar {
    private final MeterRegistry registry;
    private final ThreadPoolTaskExecutor notificationDeliveryExecutor;
    private final ThreadPoolTaskExecutor notificationDispatcherExecutor;

    @EventListener(ApplicationReadyEvent.class)
    public void registerExecutors() {
        register(registry, "notification.dispatcher", notificationDispatcherExecutor);
        register(registry, "notification.delivery", notificationDeliveryExecutor);
    }

    private void register(MeterRegistry registry, String name, ThreadPoolTaskExecutor exec) {
        ThreadPoolExecutor executor = exec.getThreadPoolExecutor();
        Gauge.builder(name + ".pool.size", executor, ThreadPoolExecutor::getPoolSize).register(registry);
        Gauge.builder(name + ".active.count", executor, ThreadPoolExecutor::getActiveCount).register(registry);
        Gauge.builder(name + ".queue.size", executor, e -> e.getQueue().size()).register(registry);
    }
}
