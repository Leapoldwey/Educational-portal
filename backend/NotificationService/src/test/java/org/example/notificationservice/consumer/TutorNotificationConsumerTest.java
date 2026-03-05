package org.example.notificationservice.consumer;

import org.example.notificationservice.service.EventProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorNotificationConsumerTest {
    @Mock
    private EventProcessingService eventProcessingService;

    @InjectMocks
    private TutorNotificationConsumer consumer;

    @Test
    void handle_validPayload_processed() {
        //given
        String payload = "{\"id\":1}";
        String eventType = "CREATED";

        //when
        consumer.handle(payload, eventType);

        //then
        verify(eventProcessingService).processEvent(payload, eventType);
        verifyNoMoreInteractions(eventProcessingService);
    }

    @Test
    void handle_serviceThrows_exceptionPropagated() {
        //given
        String payload = "{}";
        String eventType = "ERROR";
        doThrow(new RuntimeException("fail"))
                .when(eventProcessingService)
                .processEvent(payload, eventType);

        //when / then
        assertThatThrownBy(() -> consumer.handle(payload, eventType))
                .isInstanceOf(RuntimeException.class);
        verify(eventProcessingService).processEvent(payload, eventType);
    }
}