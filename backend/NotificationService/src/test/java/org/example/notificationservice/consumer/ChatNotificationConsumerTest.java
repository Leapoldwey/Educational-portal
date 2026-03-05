package org.example.notificationservice.consumer;

import org.example.notificationservice.service.EventProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChatNotificationConsumerTest {
    @Mock
    private EventProcessingService eventProcessingService;

    @InjectMocks
    private ChatNotificationConsumer consumer;

    @Test
    void handleMessage_processed() {
        //given
        consumer.handleMessage("payload", "MSG");

        //when / then
        verify(eventProcessingService).processEvent("payload", "MSG");
    }

    @Test
    void handleConversation_processed() {
        //given
        consumer.handleConversation("payload", "CONV");

        //when / then
        verify(eventProcessingService).processEvent("payload", "CONV");
    }

    @Test
    void handleConversationParticipant_processed() {
        //given
        consumer.handleConversationParticipant("payload", "PART");

        //when / then
        verify(eventProcessingService).processEvent("payload", "PART");
    }
}