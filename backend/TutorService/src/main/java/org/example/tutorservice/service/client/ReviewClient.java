package org.example.tutorservice.service.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.tutorservice.dto.ReviewDto;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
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
public class ReviewClient {
    private final WebClient backgroundWebClient;

    @Value("${web.client.uri.review}")
    private String reviewUri;

    @Cacheable(
            cacheNames = "tutor:reviewByTutorId",
            key = "#tutorId",
            unless = "#result == null"
    )
    public Optional<ReviewDto> getReviewByTutorId(UUID tutorId) {
        return Optional.ofNullable(backgroundWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(reviewUri).build(tutorId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(ReviewDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
                    } else {
                        return response.createException().flatMap(Mono::error);
                    }
                })
                .timeout(Duration.ofSeconds(3))
                .onErrorResume(ex -> {
                    log.warn("Review call failed for tutor {}: {}", tutorId, ex.toString());
                    return Mono.error(ex);
                })
                .block());
    }
}

