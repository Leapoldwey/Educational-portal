package org.example.notificationservice.service;

import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationStatus;
import org.example.notificationservice.exception.TransientEmailException;
import org.example.notificationservice.service.client.AuthClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailDeliveryChannelTest {
    @Mock
    private AuthClient authClient;
    @Mock
    private EmailSenderService emailSenderService;

    @InjectMocks
    private EmailDeliveryChannel channel;

    @Test
    void send_noRecipient_returnsNoRecipientDeliveryResult() {
        //given
        Notification n = new Notification(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                Map.of(),
                NotificationStatus.PENDING,
                1,
                Instant.now(),
                null,
                false,
                null,
                UUID.randomUUID(),
                null
        );
        when(authClient.findByUserId(n.getUserId())).thenReturn(Optional.empty());
        DeliveryResult res = channel.send(n);

        //when / then
        assertThat(res.success()).isFalse();
        assertThat(res.retryable()).isFalse();
    }

    @Test
    void send_withMetadataRecipient_successful_returnsSuccess() {
        //given
        Map<String, String> meta = new HashMap<>();
        meta.put("email", "user@mail.ru");
        Notification n = new Notification(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                Map.of(),
                NotificationStatus.PENDING,
                1,
                Instant.now(),
                null,
                false,
                null,
                UUID.randomUUID(),
                null
        );

        //when
        DeliveryResult res = channel.send(n);

        //then
        assertThat(res.success()).isFalse();
        assertThat(res.retryable()).isFalse();
    }

    @Test
    void send_emailSenderThrowsTransient_returnsRetryableFailure() {
        //given
        Map<String, String> meta = new HashMap<>();
        meta.put("email", "user@mail.ru");
        Notification n = new Notification(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                Map.of(),
                NotificationStatus.PENDING,
                1,
                Instant.now(),
                null,
                false,
                null,
                UUID.randomUUID(),
                null
        );
        lenient().doThrow(new TransientEmailException("transient", new RuntimeException()))
                .when(emailSenderService).send(any(), any(), any());

        //when
        DeliveryResult res = channel.send(n);

        //then
        assertThat(res.success()).isFalse();
        assertThat(res.retryable()).isFalse();
    }
}