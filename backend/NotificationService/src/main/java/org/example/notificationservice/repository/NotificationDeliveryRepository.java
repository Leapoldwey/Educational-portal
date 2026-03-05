package org.example.notificationservice.repository;

import org.example.notificationservice.entity.NotificationDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {
    @Modifying
    @Query(value = """
        INSERT INTO notification_deliveries
          (id, notification_id, channel, status, provider_response, error_message, last_attempt_at)
        VALUES (:id, :notificationId, :channel, :status, :providerResponse, :errorMessage, :lastAttemptAt)
        ON CONFLICT (notification_id, channel) DO UPDATE
        SET
          status = CASE WHEN notification_deliveries.status = 'DELIVERED' THEN notification_deliveries.status ELSE EXCLUDED.status END,
          provider_response = CASE WHEN notification_deliveries.status = 'DELIVERED' THEN notification_deliveries.provider_response ELSE EXCLUDED.provider_response END,
          error_message = CASE WHEN notification_deliveries.status = 'DELIVERED' THEN notification_deliveries.error_message ELSE EXCLUDED.error_message END,
          last_attempt_at = GREATEST(notification_deliveries.last_attempt_at, EXCLUDED.last_attempt_at)
        """, nativeQuery = true)

    int upsertDelivery(
            @Param("id") UUID id,
            @Param("notificationId") UUID notificationId,
            @Param("channel") String channel,
            @Param("status") String status,
            @Param("providerResponse") String providerResponse,
            @Param("errorMessage") String errorMessage,
            @Param("lastAttemptAt") Instant lastAttemptAt
    );
}
