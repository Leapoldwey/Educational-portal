package org.example.reviewservice.service.client;

import org.example.reviewservice.dto.BookingDto;
import org.example.reviewservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class BookingClientTest {
    private BookingClient createClient(HttpStatus status, String body) {
        ExchangeFunction exchangeFunction = request ->
                Mono.just(ClientResponse.create(status)
                        .header("Content-Type", "application/json")
                        .body(body == null ? "" : body)
                        .build());
        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();
        BookingClient client = new BookingClient(webClient);
        ReflectionTestUtils.setField(client, "bookingUri", "/bookings/{id}");
        return client;
    }

    @Test
    void getBooking_success_returnDto() {
        //given
        UUID id = UUID.randomUUID();
        String json = """
                {"id":"%s","studentId":"%s","tutorId":"%s","status":"COMPLETED"}
                """.formatted(id, UUID.randomUUID(), UUID.randomUUID());
        BookingClient client = createClient(HttpStatus.OK, json);

        //when
        Optional<BookingDto> result = client.getBooking(id);

        //then
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(id);
    }

    @Test
    void getBooking_notFound_throwBusinessException() {
        //given
        UUID id = UUID.randomUUID();
        BookingClient client = createClient(HttpStatus.NOT_FOUND, null);

        //when / then
        assertThrows(BusinessException.class, () -> client.getBooking(id));
    }

    @Test
    void verifyCacheAnnotation() throws Exception {
        //given
        Method method = BookingClient.class
                .getMethod("getBooking", UUID.class);

        //when
        Cacheable cacheable = method.getAnnotation(Cacheable.class);

        //then
        assertThat(cacheable).isNotNull();
        assertThat(cacheable.cacheNames())
                .containsExactly("review:bookingByBookingId");
        assertThat(cacheable.key()).isEqualTo("#bookingId");
        assertThat(cacheable.unless()).isEqualTo("#result == null");
    }
}