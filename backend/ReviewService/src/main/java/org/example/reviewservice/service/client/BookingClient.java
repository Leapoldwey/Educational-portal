package org.example.reviewservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.reviewservice.dto.BookingDto;
import org.example.reviewservice.exception.BusinessException;
import org.example.reviewservice.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class BookingClient {
    private final WebClient bookingWebClient;

    @Value("${web.client.uri.booking}")
    private String bookingUri;
    private final Duration requestTimeout = Duration.ofSeconds(3);

    @Cacheable(
            cacheNames = "review:bookingByBookingId",
            key = "#bookingId",
            unless = "#result == null"
    )
    public Optional<BookingDto> getBooking(UUID bookingId) {
        return Optional.ofNullable(bookingWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(bookingUri).build(bookingId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(BookingDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));
                    } else if (response.statusCode().is4xxClientError()) {
                        return response.createException().flatMap(Mono::error);
                    } else {
                        return response.createException().flatMap(Mono::error);
                    }
                })
                .timeout(requestTimeout)
                .block());
    }
}
