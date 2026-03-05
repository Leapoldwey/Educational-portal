package org.example.tutorservice.consumer;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.core.schedule.CompletedBookingEvent;
import org.example.tutorservice.service.OrderCounterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorOrderConsumerTest {
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private OrderCounterService orderCounterService;

    @InjectMocks
    private TutorOrderConsumer consumer;

    @Test
    void consume_nonMatchingEventType_ignored() throws Exception {
        // given
        String payload = "{\"any\":\"data\"}";
        String eventType = "other.event";

        // when
        consumer.consume(payload, eventType);

        // then
        verifyNoInteractions(orderCounterService, objectMapper);
    }

    @Test
    void consume_matchingEventType_wrappedPayload_success() throws Exception {
        // given
        String innerJson = "{\"tutorId\":\"" + UUID.randomUUID() + "\"}";
        String payload = new ObjectMapper().writeValueAsString(innerJson);
        String eventType = "schedule.completed-booking";
        CompletedBookingEvent eventObj = mock(CompletedBookingEvent.class);
        when(objectMapper.readValue(eq(payload), eq(CompletedBookingEvent.class)))
                .thenThrow(new JsonProcessingException("first") {})
                .thenReturn(eventObj);
        when(objectMapper.readValue(eq(payload), eq(String.class))).thenReturn(innerJson);
        when(objectMapper.readValue(eq(innerJson), eq(CompletedBookingEvent.class))).thenReturn(eventObj);

        // when
        consumer.consume(payload, eventType);

        // then
        verify(orderCounterService).handleCompletedEvent(eventObj, eventType);
    }

    @Test
    void consume_matchingEventType_deserializeFails_throws() throws Exception {
        // given
        String payload = "bad-payload";
        String eventType = "schedule.completed-booking";
        when(objectMapper.readValue(anyString(), eq(CompletedBookingEvent.class)))
                .thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("fail") {});
        when(objectMapper.readValue(anyString(), eq(String.class)))
                .thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("fail") {});

        // when / then
        assertThatThrownBy(() -> consumer.consume(payload, eventType))
                .isInstanceOf(JsonProcessingException.class);
        verifyNoInteractions(orderCounterService);
    }
}