package org.example.notificationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.entity.DeliveryAttempt;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.enums.NotificationStatus;
import org.example.notificationservice.repository.DeliveryAttemptRepository;
import org.example.notificationservice.repository.NotificationDeliveryRepository;
import org.example.notificationservice.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeliveryPersistenceService {
    private final NotificationRepository notificationRepository;
    private final DeliveryAttemptRepository deliveryAttemptRepository;
    private final NotificationDeliveryRepository notificationDeliveryRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveAttemptRequiresNew(UUID notificationId, NotificationChannel channel, DeliveryResult result) {
        int attemptNumber = Optional.ofNullable(deliveryAttemptRepository.findMaxAttemptNumber(notificationId, channel))
                .orElse(0) + 1;

        DeliveryAttempt attempt = buildAttempt(notificationId, channel, result, attemptNumber);
        deliveryAttemptRepository.save(attempt);
    }

    @Transactional
    public void persistAttemptAndUpsertDelivery(UUID notificationId, NotificationChannel channel, DeliveryResult result) {
        int attemptNumber = Optional.ofNullable(deliveryAttemptRepository.findMaxAttemptNumber(notificationId, channel))
                .orElse(0) + 1;
        DeliveryAttempt attempt = buildAttempt(notificationId, channel, result, attemptNumber);
        deliveryAttemptRepository.save(attempt);

        notificationDeliveryRepository.upsertDelivery(
                UUID.randomUUID(),
                notificationId,
                channel.name(),
                result.success() ? "DELIVERED" : "FAILED",
                safe(result.providerResponse()),
                safe(result.errorMessage()),
                Instant.now()
        );

        if (result.success()) {
            notificationRepository.updateStatusIfNotDelivered(
                    notificationId, NotificationStatus.DELIVERED,NotificationStatus.DELIVERED);
        } else if (!result.retryable()) {
            notificationRepository.setFailedIfNoChannelDelivered(
                    notificationId, NotificationStatus.FAILED, NotificationStatus.DELIVERED);
        }
    }

    private DeliveryAttempt buildAttempt(UUID notificationId, NotificationChannel channel, DeliveryResult result, int attemptNumber) {
        return DeliveryAttempt.builder()
                .id(UUID.randomUUID())
                .notificationId(notificationId)
                .channel(channel)
                .attemptNumber(attemptNumber)
                .attemptedAt(Instant.now())
                .success(result.success())
                .providerResponseCode(safe(result.providerResponse()))
                .errorMessage(safe(result.errorMessage()))
                .build();
    }

    private String safe(String s) {
        return s == null ? null : (s.length() <= 2000 ? s : s.substring(0, 2000));
    }
}