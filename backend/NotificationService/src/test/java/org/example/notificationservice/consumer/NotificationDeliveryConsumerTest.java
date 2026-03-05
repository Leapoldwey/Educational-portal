package org.example.notificationservice.consumer;

import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.RecoverableDataAccessException;

import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationDeliveryConsumerTest {
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationDeliveryConsumer consumer;

    @Test
    void onMessage_validCommand_sent() {
        //given
        DeliveryCommand command = mock(DeliveryCommand.class);

        //when / then
        consumer.onMessage(command);
        verify(notificationService).sendNotification(command);
    }

    @Test
    void onMessage_recoverableException_rethrown() {
        //given
        DeliveryCommand command = mock(DeliveryCommand.class);
        doThrow(new RecoverableDataAccessException("retry") {})
                .when(notificationService)
                .sendNotification(command);

        //when / then
        assertThatThrownBy(() -> consumer.onMessage(command))
                .isInstanceOf(RecoverableDataAccessException.class);
        verify(notificationService).sendNotification(command);
    }

    @Test
    void onMessage_unhandledException_loggedAndRethrown() {
        //given
        DeliveryCommand command = mock(DeliveryCommand.class);
        when(command.notificationId()).thenReturn(UUID.randomUUID());

        //when / then
        doThrow(new RuntimeException("boom"))
                .when(notificationService)
                .sendNotification(command);
        assertThatThrownBy(() -> consumer.onMessage(command))
                .isInstanceOf(RuntimeException.class);
        verify(notificationService).sendNotification(command);
    }
}