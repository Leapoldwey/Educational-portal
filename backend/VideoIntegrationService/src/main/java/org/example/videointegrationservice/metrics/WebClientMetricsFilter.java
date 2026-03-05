package org.example.videointegrationservice.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class WebClientMetricsFilter {

    private final MeterRegistry registry;
    private static final Pattern UUID_PATTERN =
            Pattern.compile("\\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\b");

    public ExchangeFilterFunction metricsFilter(String clientName) {
        return (request, next) -> {
            Timer.Sample sample = Timer.start(registry);
            String rawPath = request.url().getPath();
            String path = normalizePath(rawPath);
            String method = request.method().name();

            return next.exchange(request)
                    .doOnSuccess(response -> {
                        String status = String.valueOf(response.statusCode().value());
                        sample.stop(registry.timer("webclient.calls.seconds",
                                "client", clientName,
                                "uri", path,
                                "method", method,
                                "status", status));
                        registry.counter("webclient.calls.count",
                                "client", clientName,
                                "uri", path,
                                "method", method,
                                "status", status).increment();
                    })
                    .doOnError(throwable -> {
                        sample.stop(registry.timer("webclient.calls.seconds",
                                "client", clientName,
                                "uri", path,
                                "method", method,
                                "status", "ERROR"));
                        registry.counter("webclient.calls.count",
                                "client", clientName,
                                "uri", path,
                                "method", method,
                                "status", "ERROR").increment();
                    });
        };
    }

    private String normalizePath(String path) {
        if (path == null) {
            return "unknown";
        }
        String p = UUID_PATTERN.matcher(path).replaceAll("{id}");
        p = p.replaceAll("/\\d+", "/{num}");
        return p;
    }
}