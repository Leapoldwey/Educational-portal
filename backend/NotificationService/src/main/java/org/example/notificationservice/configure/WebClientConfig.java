package org.example.notificationservice.configure;

import org.example.notificationservice.metrics.WebClientMetricsFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    @Value("${web.client.base-url.auth}")
    private String authBaseUrl;

    @Value("${web.client.base-url.student}")
    private String studentBaseUrl;

    @Value("${web.client.base-url.tutor}")
    private String tutorBaseUrl;

    @Bean
    public WebClient authWebClient(WebClient.Builder builder,
                                   OAuth2AuthorizedClientManager authorizedClientManager,
                                   WebClientMetricsFilter metricsFilter) {
        ServletOAuth2AuthorizedClientExchangeFilterFunction oauth2 =
                new ServletOAuth2AuthorizedClientExchangeFilterFunction(
                        authorizedClientManager
                );

        oauth2.setDefaultClientRegistrationId("auth");

        return builder
                .baseUrl(authBaseUrl)
                .filter(metricsFilter.metricsFilter("auth"))
                .apply(oauth2.oauth2Configuration())
                .build();
    }

    @Bean
    public WebClient studentWebClient(WebClient.Builder builder,
                                      OAuth2AuthorizedClientManager authorizedClientManager,
                                      WebClientMetricsFilter metricsFilter) {
        ServletOAuth2AuthorizedClientExchangeFilterFunction oauth2 =
                new ServletOAuth2AuthorizedClientExchangeFilterFunction(
                        authorizedClientManager
                );

        oauth2.setDefaultClientRegistrationId("auth");

        return builder
                .baseUrl(studentBaseUrl)
                .filter(metricsFilter.metricsFilter("student"))
                .apply(oauth2.oauth2Configuration())
                .build();
    }

    @Bean
    public WebClient tutorWebClient(WebClient.Builder builder,
                                    OAuth2AuthorizedClientManager authorizedClientManager,
                                    WebClientMetricsFilter metricsFilter) {
        ServletOAuth2AuthorizedClientExchangeFilterFunction oauth2 =
                new ServletOAuth2AuthorizedClientExchangeFilterFunction(
                        authorizedClientManager
                );

        oauth2.setDefaultClientRegistrationId("auth");

        return builder
                .baseUrl(tutorBaseUrl)
                .filter(metricsFilter.metricsFilter("tutor"))
                .apply(oauth2.oauth2Configuration())
                .build();
    }
}
