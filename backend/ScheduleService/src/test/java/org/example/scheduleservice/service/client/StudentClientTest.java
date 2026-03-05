package org.example.scheduleservice.service.client;

import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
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
class StudentClientTest {
    private StudentClient createClient(HttpStatus status, String body) {
        ExchangeFunction exchangeFunction = request ->
                Mono.just(ClientResponse.create(status)
                        .header("Content-Type", "application/json")
                        .body(body == null ? "" : body)
                        .build());

        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();

        StudentClient client = new StudentClient(webClient);
        org.springframework.test.util.ReflectionTestUtils
                .setField(client, "studentUri", "/students/{id}");
        return client;
    }

    @Test
    void findByUserId_success_returnsDto() {
        //given
        UUID id = UUID.randomUUID();
        String json = """
                {"id":"%s","displayName":"Ivan"}
                """.formatted(id);
        StudentClient client = createClient(HttpStatus.OK, json);

        //when
        Optional<StudentDto> result = client.findByUserId(id);

        //then
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(id);
    }

    @Test
    void findByUserId_notFound_throwsBusinessException() {
        //given
        UUID id = UUID.randomUUID();
        StudentClient client = createClient(HttpStatus.NOT_FOUND, null);

        //when / then
        assertThrows(BusinessException.class, () -> client.findByUserId(id));
    }

    @Test
    void findByUserId_verifyCacheAnnotation() throws NoSuchMethodException {
        //given
        Method method = ProfileResolver.class.getMethod("getStudentByUser", UUID.class);
        Cacheable cacheable = method.getAnnotation(Cacheable.class);

        //when then
        assertThat(cacheable).isNotNull();
        assertThat(cacheable.cacheNames()).containsExactly("schedule:studentByUserId");
        assertThat(cacheable.key()).isEqualTo("#userId");
        assertThat(cacheable.unless()).isEqualTo("#result == null");
    }
}