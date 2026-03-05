package org.example.notificationservice.metrics;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SenderMetricsConfig {
    @Bean
    public Timer sendTimer(MeterRegistry registry) {
        return Timer.builder("notification.send.duration.seconds")
                .description("Duration of notification send operations")
                .publishPercentiles(0.5, 0.95)
                .publishPercentileHistogram(false)
                .register(registry);
    }

    @Bean
    public DistributionSummary payloadSizeSummary(MeterRegistry registry) {
        return DistributionSummary.builder("notification.payload.size.bytes")
                .description("Notification payload sizes in bytes")
                .baseUnit("bytes")
                .register(registry);
    }
}
