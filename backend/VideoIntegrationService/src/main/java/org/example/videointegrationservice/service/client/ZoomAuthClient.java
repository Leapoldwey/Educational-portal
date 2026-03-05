package org.example.videointegrationservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.dto.ZoomTokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class ZoomAuthClient {
    private final WebClient zoomAuthWebClient;

    @Value("${web.client.uri.zoom-auth}")
    private String zoomAuthUri;

    @Value("${zoom.account-id}")
    private String accountId;
    @Value("${zoom.client-id}")
    private String clientId;
    @Value("${zoom.client-secret}")
    private String clientSecret;

    public ZoomTokenResponse fetchToken() {
        return zoomAuthWebClient.post()
                .uri(zoomAuthUri + accountId)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .headers(h -> h.setBasicAuth(clientId, clientSecret))
                .retrieve()
                .bodyToMono(ZoomTokenResponse.class)
                .block();
    }

    public String getAccessToken() {
        return zoomAuthWebClient.post()
                .uri(zoomAuthUri + accountId)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .headers(h -> h.setBasicAuth(clientId, clientSecret))
                .retrieve()
                .bodyToMono(ZoomTokenResponse.class)
                .map(ZoomTokenResponse::accessToken)
                .block();
    }
}