package org.example.tutorservice.consumer;

import lombok.RequiredArgsConstructor;
import org.example.core.tutor.TutorViewedEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
public class TutorViewedConsumer {
    private final StringRedisTemplate redis;

    @KafkaListener(topics = "tutor.viewed", groupId = "tutor-views-processor",
            containerFactory = "jsonKafkaListenerContainerFactory")
    public void consume(@Payload TutorViewedEvent event) {
        String tutorId = event.tutorId().toString();

        Long val = redis.opsForValue().increment("tutors:views:" + tutorId);
        if (val != null && val == 1L) {
            redis.expire("tutors:views:" + tutorId, Duration.ofDays(7));
        }
        redis.opsForSet().add("tutors:active", tutorId);
    }
}
