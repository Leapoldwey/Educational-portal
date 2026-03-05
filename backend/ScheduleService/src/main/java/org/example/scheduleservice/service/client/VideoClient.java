package org.example.scheduleservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.video.CreateVideoMeetingRequest;
import org.example.scheduleservice.dto.video.VideoMeetingResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoClient {
    private final WebClient videoWebClient;

    private final Duration requestTimeout = Duration.ofSeconds(15);

    @Value("${web.client.uri.createVideo}")
    private String createVideoUri;
    @Value("${web.client.uri.deleteVideo}")
    private String deleteVideoUri;

    public Optional<VideoMeetingResponse> createMeeting(CreateVideoMeetingRequest request) {
        VideoMeetingResponse response = videoWebClient.post()
                .uri(createVideoUri)
                .bodyValue(request)
                .exchangeToMono(resp -> {
                    if (resp.statusCode().is2xxSuccessful()) {
                        return resp.bodyToMono(VideoMeetingResponse.class);
                    }
                    return resp.createException().flatMap(Mono::error);
                })
                .timeout(requestTimeout)
                .block();

        return Optional.ofNullable(response);
    }

    public void deleteMeeting(UUID bookingId) {
        videoWebClient.delete()
                .uri(uriBuilder ->
                        uriBuilder
                                .path(deleteVideoUri)
                                .build(bookingId)
                )
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return Mono.empty();
                    }
                    return response.createException().flatMap(Mono::error);
                })
                .timeout(requestTimeout)
                .block();
    }
}
