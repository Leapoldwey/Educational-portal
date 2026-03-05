package org.example.notificationservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.UserDto;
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

@Service
@RequiredArgsConstructor
public class AuthClient {
    @Value("${web.client.uri.user}")
    private String userUri;
    private final WebClient authWebClient;
    private final Duration requestTimeout = Duration.ofSeconds(3);

    @Cacheable(
            cacheNames = "notification:userByUserId",
            key = "#userId",
            unless = "#result == null"
    )
    public Optional<UserDto> findByUserId(UUID userId) {
        UserDto userDto = authWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(userUri).build(userId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(UserDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.USER_NOT_FOUND, userId));
                    } else if (response.statusCode().is4xxClientError()) {
                        return response.createException().flatMap(Mono::error);
                    } else {
                        return response.createException().flatMap(Mono::error);
                    }
                })
                .timeout(requestTimeout)
                .block();

        return Optional.ofNullable(userDto);
    }
}
