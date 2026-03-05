package org.example.scheduleservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudentClient {
    private final WebClient studentWebClient;
    private final Duration requestTimeout = Duration.ofSeconds(3);

    @Value("${web.client.uri.student}")
    private String studentUri;

    public Optional<StudentDto> findByUserId(UUID userId) {
        StudentDto studentDto = studentWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(studentUri).build(userId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(StudentDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.STUDENT_NOT_FOUND));
                    } else if (response.statusCode().is4xxClientError()) {
                        return response.createException().flatMap(Mono::error);
                    } else {
                        return response.createException().flatMap(Mono::error);
                    }
                })
                .timeout(requestTimeout)
                .block();

        return Optional.ofNullable(studentDto);
    }
}
