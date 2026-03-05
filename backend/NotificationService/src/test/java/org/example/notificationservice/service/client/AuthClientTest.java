package org.example.notificationservice.service.client;

import org.example.notificationservice.dto.UserDto;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class AuthClientTest {

    private AuthClient createClient(HttpStatus status, String body) {
        ExchangeFunction exchangeFunction = request ->
                Mono.just(ClientResponse.create(status)
                        .header("Content-Type", "application/json")
                        .body(body == null ? "" : body)
                        .build());

        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();

        AuthClient client = new AuthClient(webClient);
        ReflectionTestUtils.setField(client, "userUri", "/users/{id}");

        return client;
    }

    @Test
    void findByUserId_success_returnsDto() {
        // given
        UUID userId = UUID.randomUUID();
        String json = """
                {
                    "id": "%s",
                    "email": "user@mail.ru",
                    "displayName": "Mihail"
                }
                """.formatted(userId);

        AuthClient client = createClient(HttpStatus.OK, json);

        // when
        Optional<UserDto> result = client.findByUserId(userId);

        // then
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(userId);
        assertThat(result.get().email()).isEqualTo("user@mail.ru");
    }

    @Test
    void findByUserId_notFound_throwsBusinessException() {
        // given
        UUID userId = UUID.randomUUID();
        AuthClient client = createClient(HttpStatus.NOT_FOUND, null);

        // when & then
        assertThatThrownBy(() -> client.findByUserId(userId))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> {
                    BusinessException businessException = (BusinessException) exception;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
                });
    }

    @Test
    void findByUserId_badRequest_throwsWebClientException() {
        // given
        UUID userId = UUID.randomUUID();
        AuthClient client = createClient(HttpStatus.BAD_REQUEST, "Bad request");

        // when & then
        assertThatThrownBy(() -> client.findByUserId(userId))
                .isInstanceOf(WebClientResponseException.class);
    }

    @Test
    void findByUserId_serverError_throwsWebClientException() {
        // given
        UUID userId = UUID.randomUUID();
        AuthClient client = createClient(HttpStatus.INTERNAL_SERVER_ERROR, null);

        // when & then
        assertThatThrownBy(() -> client.findByUserId(userId))
                .isInstanceOf(WebClientResponseException.class);
    }

    @Test
    void findByUserId_withCustomUserUri_usesCorrectPath() {
        // given
        UUID userId = UUID.randomUUID();
        String customUri = "/custom/users/{userId}";

        ExchangeFunction exchangeFunction = request -> {
            assertThat(request.url().getPath()).isEqualTo("/custom/users/" + userId);

            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("""
                            {
                                "id": "%s",
                                "email": "user@mail.ru"
                            }
                            """.formatted(userId))
                    .build());
        };

        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();

        AuthClient client = new AuthClient(webClient);
        ReflectionTestUtils.setField(client, "userUri", customUri);

        // when
        Optional<UserDto> result = client.findByUserId(userId);

        // then
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(userId);
    }

    @Test
    void findByUserId_withTimeout_shouldCompleteWithinTimeout() {
        // given
        UUID userId = UUID.randomUUID();

        ExchangeFunction exchangeFunction = request ->
                Mono.delay(Duration.ofSeconds(1))
                        .then(Mono.just(ClientResponse.create(HttpStatus.OK)
                                .header("Content-Type", "application/json")
                                .body("""
                                        {
                                            "id": "%s",
                                            "email": "user@mail.ru"
                                        }
                                        """.formatted(userId))
                                .build()));

        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();
        AuthClient client = new AuthClient(webClient);
        ReflectionTestUtils.setField(client, "userUri", "/users/{id}");

        // when
        long startTime = System.currentTimeMillis();
        Optional<UserDto> result = client.findByUserId(userId);
        long duration = System.currentTimeMillis() - startTime;

        // then
        assertThat(result).isPresent();
        assertThat(duration).isLessThan(2000);
    }
}