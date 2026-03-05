package org.example.notificationservice.service.client;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.StudentDto;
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
public class StudentClient {
    @Value("${web.client.uri.student}")
    private String studentUri;

    private final WebClient studentWebClient;
    private final Duration requestTimeout = Duration.ofSeconds(3);

    @Cacheable(
            cacheNames = "notifications:studentByStudentId",
            key = "#studentId",
            unless = "#result == null"
    )
    public Optional<StudentDto> findByStudentId(UUID studentId) {
        StudentDto studentDto = studentWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(studentUri).build(studentId))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(StudentDto.class);
                    } else if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.error(new BusinessException(ErrorCode.STUDENT_NOT_FOUND, studentId));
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
