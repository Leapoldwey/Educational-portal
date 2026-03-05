package org.example.tutorservice.config;

import org.example.tutorservice.metrics.WebClientMetricsFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Configuration
public class WebClientConfig {
    @Value("${web.client.base-url.review}")
    private String reviewBaseUrl;

    @Bean
    public WebClient backgroundWebClient(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientService authorizedClientService,
            WebClientMetricsFilter metricsFilter) {

        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                        clientRegistrationRepository, authorizedClientService);

        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build()
        );

        ExchangeFilterFunction oauth2Filter = (request, next) -> {
            OAuth2AuthorizeRequest authRequest = OAuth2AuthorizeRequest.withClientRegistrationId("auth")
                    .principal("tutor-service")
                    .build();

            OAuth2AuthorizedClient client = manager.authorize(authRequest);
            if (client == null || client.getAccessToken() == null) {
                return Mono.error(new IllegalStateException("Unable to authorize client 'review-client'"));
            }
            String token = client.getAccessToken().getTokenValue();

            ClientRequest newReq = ClientRequest.from(request)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .build();

            return next.exchange(newReq);
        };

        return WebClient.builder()
                .filter(metricsFilter.metricsFilter("review"))
                .baseUrl(reviewBaseUrl)
                .filter(oauth2Filter)
                .build();
    }
}
