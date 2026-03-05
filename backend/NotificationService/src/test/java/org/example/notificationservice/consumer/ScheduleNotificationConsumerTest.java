package org.example.notificationservice.consumer;

import org.example.notificationservice.service.EventProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ScheduleNotificationConsumerTest {
    @Mock
    private EventProcessingService eventProcessingService;

    @InjectMocks
    private ScheduleNotificationConsumer consumer;

    @Test
    void handle_validPayload_processed() {
        consumer.handle("payload", "BOOKED");

        verify(eventProcessingService).processEvent("payload", "BOOKED");
    }
}