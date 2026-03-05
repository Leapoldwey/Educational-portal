package org.example.notificationservice.service.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.notificationservice.dto.TutorDto;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TutorClient {
    @Value("${web.client.uri.user-id-by-tutor}")
    private String tutorUri;

    private final WebClient tutorWebClient;
    private final Duration requestTimeout = Duration.ofSeconds(3);

    @Cacheable(
            cacheNames = "notification:tutorByTutorId",
            key = "#tutorId",
            unless = "#result == null"
    )
    public Optional<TutorDto> findByTutorId(UUID tutorId) {
        TutorDto tutorDto = tutorWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(tutorUri).build(tutorId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(TutorDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.STUDENT_NOT_FOUND, tutorId));
                    } else if (response.statusCode().is4xxClientError()) {
                        return response.createException().flatMap(Mono::error);
                    } else {
                        return response.createException().flatMap(Mono::error);
                    }
                })
                .timeout(requestTimeout)
                .block();

        return Optional.ofNullable(tutorDto);
    }
}
