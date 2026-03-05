package org.example.chatservice.consumer;

import org.example.chatservice.service.PresenceService;
import org.example.core.notification.WsNotificationEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WSNotificationConsumerTest {
    @Mock
    private PresenceService presenceService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private WSNotificationConsumer consumer;

    @Test
    void onWsNotification_userOffline_skipsSend() {
        // given
        UUID userId = UUID.randomUUID();
        WsNotificationEvent event = mock(WsNotificationEvent.class);
        when(event.userId()).thenReturn(userId);
        when(presenceService.isUserOnline(userId)).thenReturn(false);

        // when
        consumer.onWsNotification(event);

        // then
        verify(presenceService).isUserOnline(userId);
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void onWsNotification_userOnline_sendsNotification() {
        // given
        UUID userId = UUID.randomUUID();
        WsNotificationEvent event = mock(WsNotificationEvent.class);
        when(event.userId()).thenReturn(userId);
        when(presenceService.isUserOnline(userId)).thenReturn(true);

        // when
        consumer.onWsNotification(event);

        // then
        ArgumentCaptor<String> userCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> destCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<WsNotificationEvent> payloadCaptor = ArgumentCaptor.forClass(WsNotificationEvent.class);
        verify(messagingTemplate).convertAndSendToUser(
                userCaptor.capture(),
                destCaptor.capture(),
                payloadCaptor.capture()
        );
        assertThat(userCaptor.getValue()).isEqualTo(userId.toString());
        assertThat(destCaptor.getValue()).isEqualTo("/queue/notifications");
        assertThat(payloadCaptor.getValue()).isSameAs(event);
    }
}