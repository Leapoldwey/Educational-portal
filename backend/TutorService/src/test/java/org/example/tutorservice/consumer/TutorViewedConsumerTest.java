package org.example.tutorservice.consumer;

import org.example.core.schedule.CompletedBookingEvent;
import org.example.core.tutor.TutorViewedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorViewedConsumerTest {
    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private SetOperations<String, String> setOps;

    @InjectMocks
    private TutorViewedConsumer consumer;

    @Test
    void consume_incrementOne_setsExpireAndAddsToSet() {
        // given
        UUID tutorId = UUID.randomUUID();
        TutorViewedEvent event = mock(TutorViewedEvent.class);
        when(event.tutorId()).thenReturn(tutorId);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(redis.opsForSet()).thenReturn(setOps);
        when(valueOps.increment("tutors:views:" + tutorId)).thenReturn(1L);

        // when
        consumer.consume(event);

        // then
        verify(valueOps).increment("tutors:views:" + tutorId);
        verify(redis).expire("tutors:views:" + tutorId, Duration.ofDays(7));
        verify(setOps).add("tutors:active", tutorId.toString());
    }

    @Test
    void consume_incrementMore_noExpireAddsToSet() {
        // given
        UUID tutorId = UUID.randomUUID();
        TutorViewedEvent event = mock(TutorViewedEvent.class);
        when(event.tutorId()).thenReturn(tutorId);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(redis.opsForSet()).thenReturn(setOps);
        when(valueOps.increment("tutors:views:" + tutorId)).thenReturn(5L);

        // when
        consumer.consume(event);

        // then
        verify(valueOps).increment("tutors:views:" + tutorId);
        verify(redis, never()).expire(anyString(), any());
        verify(setOps).add("tutors:active", tutorId.toString());
    }
}