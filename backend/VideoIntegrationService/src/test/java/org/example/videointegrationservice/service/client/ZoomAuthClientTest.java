package org.example.videointegrationservice.service.client;

import org.example.videointegrationservice.dto.ZoomTokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ZoomAuthClientTest {

    @Mock
    private WebClient zoomAuthWebClient;

    @Mock
    private WebClient.RequestBodyUriSpec requestBodyUriSpec;
    @Mock
    private WebClient.RequestHeadersSpec<?> requestHeadersSpec;
    @Mock
    private WebClient.ResponseSpec responseSpec;

    @InjectMocks
    private ZoomAuthClient client;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(client, "zoomAuthUri", "https://auth.example.com/acc/");
        ReflectionTestUtils.setField(client, "accountId", "account123");
        ReflectionTestUtils.setField(client, "clientId", "cid");
        ReflectionTestUtils.setField(client, "clientSecret", "csecret");
    }

    @Test
    void fetchToken_returnsZoomTokenResponse() {
        // given
        ZoomTokenResponse resp = new ZoomTokenResponse
                ("access", "refresh", 3600);
        when(zoomAuthWebClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri("https://auth.example.com/acc/" + "account123")).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.header(eq(HttpHeaders.CONTENT_TYPE), eq(MediaType.APPLICATION_FORM_URLENCODED_VALUE)))
                .thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.headers(any())).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ZoomTokenResponse.class)).thenReturn(Mono.just(resp));

        // when
        ZoomTokenResponse actual = client.fetchToken();

        // then
        assertThat(actual).isEqualTo(resp);
        verify(requestBodyUriSpec).headers(any());
        verify(responseSpec).bodyToMono(ZoomTokenResponse.class);
    }

    @Test
    void getAccessToken_returnsStringAccessToken() {
        // given
        ZoomTokenResponse resp = new ZoomTokenResponse("access-xyz", "refresh",  3600);
        when(zoomAuthWebClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri("https://auth.example.com/acc/" + "account123")).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.header(eq(HttpHeaders.CONTENT_TYPE), eq(MediaType.APPLICATION_FORM_URLENCODED_VALUE)))
                .thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.headers(any())).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ZoomTokenResponse.class)).thenReturn(Mono.just(resp));

        // when
        String token = client.getAccessToken();

        // then
        assertThat(token).isEqualTo("access-xyz");
        verify(responseSpec).bodyToMono(ZoomTokenResponse.class);
    }
}