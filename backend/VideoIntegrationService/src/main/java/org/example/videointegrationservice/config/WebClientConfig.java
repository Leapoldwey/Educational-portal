package org.example.videointegrationservice.config;

import org.example.videointegrationservice.metrics.WebClientMetricsFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    @Value("${web.client.base-url.zoom-auth}")
    private String zoomAuthClientBaseUrl;

    @Value("${web.client.base-url.zoom-api}")
    private String zoomApiClientBaseUrl;

    @Bean
    public WebClient zoomAuthWebClient(WebClient.Builder builder,
                                       WebClientMetricsFilter metricsFilter
    ) {
        return builder
                .baseUrl(zoomAuthClientBaseUrl)
                .filter(metricsFilter.metricsFilter("auth"))
                .build();
    }

    @Bean
    public WebClient zoomApiWebClient(WebClient.Builder builder,
                                      WebClientMetricsFilter metricsFilter
    ) {
        return builder
                .baseUrl(zoomApiClientBaseUrl)
                .filter(metricsFilter.metricsFilter("api"))
                .build();
    }
}
