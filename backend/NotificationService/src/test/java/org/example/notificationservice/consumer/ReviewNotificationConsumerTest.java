package org.example.notificationservice.consumer;

import org.example.notificationservice.service.EventProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ReviewNotificationConsumerTest {
    @Mock
    private EventProcessingService eventProcessingService;

    @InjectMocks
    private ReviewNotificationConsumer consumer;

    @Test
    void handle_validPayload_processed() {
        //given
        consumer.handle("payload", "REVIEW_CREATED");

        //then / then
        verify(eventProcessingService).processEvent("payload", "REVIEW_CREATED");
    }
}