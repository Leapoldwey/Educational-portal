package org.example.notificationservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.DeliveryCommand;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.dto.NotificationCreated;
import org.example.notificationservice.dto.NotificationCreatedEvent;
import org.example.notificationservice.dto.notification.NotificationDto;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.enums.NotificationStatus;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.exception.TransientEmailException;
import org.example.notificationservice.mapper.NotificationMapper;
import org.example.notificationservice.repository.NotificationRepository;
import org.example.notificationservice.service.DeliveryChannel;
import org.example.notificationservice.service.DeliveryPersistenceService;
import org.example.notificationservice.service.NotificationService;
import org.example.notificationservice.service.registry.ChannelRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final ChannelRegistry channelRegistry;
    private final Executor notificationDeliveryExecutor;
    private final NotificationMapper notificationMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationRepository notificationRepository;
    private final DeliveryPersistenceService persistenceService;

    private final Duration sendTimeout = Duration.ofDays(5);

    @Override
    @Transactional
    public NotificationCreated createAndDispatch(Notification notification) {
        if (notification.getSourceEventId() != null &&
                notificationRepository.existsBySourceEventTypeAndSourceEventIdAndUserId(
                        notification.getSourceEventType(),
                        notification.getSourceEventId(),
                        notification.getUserId())) {
            Notification existing = notificationRepository.findById(notification.getId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND, notification.getId()));

            return notificationMapper.toCreatedDto(existing);
        }

        notification.setId(UUID.randomUUID());
        notification.setCreatedAt(Instant.now());
        notification.setStatus(NotificationStatus.PENDING);
        notificationRepository.save(notification);

        eventPublisher.publishEvent(new NotificationCreatedEvent(notification.getId()));

        return notificationMapper.toCreatedDto(notification);
    }

    public void sendNotification(DeliveryCommand command) {
        UUID notifId = command.notificationId();
        NotificationChannel channel = NotificationChannel.valueOf(command.channel());

        Notification notification = notificationRepository.findById(notifId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND, notifId));

        DeliveryChannel deliveryChannel = channelRegistry.get(channel);

        DeliveryResult result;
        try {
            CompletableFuture<DeliveryResult> f = CompletableFuture.supplyAsync(
                    () -> deliveryChannel.send(notification), notificationDeliveryExecutor);

            result = f.get(sendTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException te) {
            persistenceService.saveAttemptRequiresNew(notifId, channel, retryableDelivery(te.getMessage()));
            throw new RecoverableDataAccessException("timeout", te);
        } catch (TransientEmailException tee) {
            persistenceService.saveAttemptRequiresNew(notifId, channel, retryableDelivery(tee.getMessage()));
            throw new RecoverableDataAccessException("transient", tee);
        } catch (Exception ex) {
            result = nonRetryableDelivery(ex.getMessage());
        }

        persistenceService.persistAttemptAndUpsertDelivery(notifId, channel, result);

        if (result.retryable()) {
            throw new RecoverableDataAccessException("transient: " + result.providerResponse());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationDto> findAllByUserId(UUID userId, Pageable pageable) {
        Page<Notification> notifications = notificationRepository.findAllByUserId(userId, pageable);

        return notifications.map(notificationMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationDto findById(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND, notificationId));

        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOR_YOU);
        }

        return notificationMapper.toDto(notification);
    }

    @Override
    @Transactional
    public void readNotification(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND, notificationId));

        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOR_YOU);
        }

        notification.setStatus(NotificationStatus.READ);

        notificationRepository.save(notification);
    }

    private DeliveryResult retryableDelivery(String message) {
        return new DeliveryResult(false, true, null, message, -1);
    }

    private DeliveryResult nonRetryableDelivery(String message) {
        return new DeliveryResult(false, false, null, message, -1);
    }

}
