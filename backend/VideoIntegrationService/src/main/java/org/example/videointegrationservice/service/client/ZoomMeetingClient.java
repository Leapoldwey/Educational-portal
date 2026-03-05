package org.example.videointegrationservice.service.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.videointegrationservice.dto.ZoomCreateMeetingRequest;
import org.example.videointegrationservice.dto.ZoomMeetingResponse;
import org.example.videointegrationservice.service.ZoomTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Slf4j
@Service
@RequiredArgsConstructor
public class ZoomMeetingClient {
    private final WebClient zoomApiWebClient;
    private final ZoomTokenService zoomTokenService;
    private final ZoomTokenService zoomMeetingTokenService;

    @Value("${web.client.uri.zoom-api}")
    private String zoomApiClientUri;
    @Value("${web.client.uri.delete-meeting}")
    private String zoomDeleteUri;


    public ZoomMeetingResponse createMeeting(String topic,
                                             LocalDateTime start,
                                             int durationMinutes) {
        String token = zoomTokenService.getAccessToken();

        ZoomCreateMeetingRequest request =
                new ZoomCreateMeetingRequest(
                        topic,
                        2,
                        start.atZone(ZoneId.of("UTC")).toString(),
                        durationMinutes,
                        "UTC"
                );

        return zoomApiWebClient.post()
                .uri(zoomApiClientUri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(ZoomMeetingResponse.class)
                .block();
    }

    public void deleteMeeting(String meetingId) {
        String token = zoomMeetingTokenService.getAccessToken();

        zoomApiWebClient.delete()
                .uri(zoomDeleteUri, meetingId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchangeToMono(resp ->
                        resp.bodyToMono(String.class)
                                .flatMap(body -> {
                                    if (resp.statusCode().is2xxSuccessful())
                                        return Mono.empty();
                                    return Mono.error(new RuntimeException(
                                            "Zoom delete failed: " + body
                                    ));
                                })
                )
                .block();
    }
}