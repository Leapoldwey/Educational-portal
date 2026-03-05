package org.example.notificationservice.service.client;

import org.example.notificationservice.dto.TutorDto;
import org.example.notificationservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class TutorClientTest {
    private TutorClient createClient(HttpStatus status, String body) {
        ExchangeFunction exchangeFunction = request ->
                Mono.just(ClientResponse.create(status)
                        .header("Content-Type", "application/json")
                        .body(body == null ? "" : body)
                        .build());

        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();

        TutorClient client = new TutorClient(webClient);
        org.springframework.test.util.ReflectionTestUtils
                .setField(client, "tutorUri", "/tutors/{id}");
        return client;
    }

    @Test
    void findByUserId_success_returnsDto() {
        //given
        UUID id = UUID.randomUUID();
        String json = """
                {"id":"%s","displayName":"Ivan"}
                """.formatted(id);
        TutorClient client = createClient(HttpStatus.OK, json);

        //when
        Optional<TutorDto> result = client.findByTutorId(id);

        //then
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(id);
    }

    @Test
    void findByUserId_notFound_throwBusinessException() {
        //given
        UUID id = UUID.randomUUID();
        TutorClient client = createClient(HttpStatus.NOT_FOUND, null);

        //when / then
        assertThatThrownBy(() -> client.findByTutorId(id))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void findByUserId_serverError_throwWebClientException() {
        //given
        UUID id = UUID.randomUUID();
        TutorClient client = createClient(HttpStatus.INTERNAL_SERVER_ERROR, null);

        //when / then
        assertThatThrownBy(() -> client.findByTutorId(id))
                .isInstanceOf(WebClientResponseException.class);
    }
}