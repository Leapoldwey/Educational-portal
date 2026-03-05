package org.example.notificationservice.repository;

import org.example.notificationservice.entity.DeliveryAttempt;
import org.example.notificationservice.enums.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface DeliveryAttemptRepository extends JpaRepository<DeliveryAttempt, UUID> {
    @Query("select coalesce(max(a.attemptNumber), 0) from DeliveryAttempt a where a.notificationId = :notifId and a.channel = :channel")
    Integer findMaxAttemptNumber(@Param("notifId") UUID notifId, @Param("channel") NotificationChannel channel);
}
