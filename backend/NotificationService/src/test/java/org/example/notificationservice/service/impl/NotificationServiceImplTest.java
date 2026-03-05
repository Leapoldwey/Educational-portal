package org.example.notificationservice.service.impl;

import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.dto.NotificationCreated;
import org.example.notificationservice.dto.NotificationCreatedEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.enums.NotificationStatus;
import org.example.notificationservice.mapper.NotificationMapper;
import org.example.notificationservice.repository.NotificationRepository;
import org.example.notificationservice.service.DeliveryChannel;
import org.example.notificationservice.service.DeliveryPersistenceService;
import org.example.notificationservice.service.registry.ChannelRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {
    @Mock
    private ChannelRegistry channelRegistry;
    private final Executor directExecutor = Runnable::run;
    @Mock
    private NotificationMapper notificationMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private DeliveryPersistenceService persistenceService;

    @InjectMocks
    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(channelRegistry, directExecutor, notificationMapper, eventPublisher,
                notificationRepository, persistenceService);
    }

    @Test
    void createAndDispatch_whenNewNotification_savesAndPublishesEvent_andReturnsCreatedDto() {
        // given
        Notification notification = new Notification();
        notification.setUserId(UUID.randomUUID());
        notification.setBody("b");
        NotificationCreated createdDto = new NotificationCreated(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                NotificationChannel.EMAIL,
                Map.of(),
                NotificationStatus.PENDING,
                1,
                Instant.now(),
                null,
                true,
                null,
                UUID.randomUUID(),
                null
        );
        when(notificationMapper.toCreatedDto(any())).thenReturn(createdDto);

        // when
        NotificationCreated result = service.createAndDispatch(notification);

        // then
        assertThat(result).isEqualTo(createdDto);
        verify(notificationRepository).save(any(Notification.class));
        verify(eventPublisher).publishEvent(any(NotificationCreatedEvent.class));
        verify(notificationMapper).toCreatedDto(any(Notification.class));
    }

    @Test
    void sendNotification_whenDeliverySucceeds_persistsAttemptAndDoesNotThrow() throws Exception {
        // given
        UUID notifId = UUID.randomUUID();
        Notification notification = new Notification();
        notification.setId(notifId);
        notification.setUserId(UUID.randomUUID());
        notification.setBody("b");
        when(notificationRepository.findById(notifId)).thenReturn(Optional.of(notification));

        DeliveryChannel deliveryChannel = mock(DeliveryChannel.class);
        when(channelRegistry.get(NotificationChannel.EMAIL)).thenReturn(deliveryChannel);
        when(deliveryChannel.send(any())).thenReturn(new DeliveryResult(true, false, "ok", null, 1));
        DeliveryCommand command = new DeliveryCommand(
                notifId, NotificationChannel.EMAIL.name(), 1
        );

        // when
        service.sendNotification(command);

        // then
        verify(persistenceService).persistAttemptAndUpsertDelivery(eq(notifId), eq(NotificationChannel.EMAIL), any(DeliveryResult.class));
    }
}