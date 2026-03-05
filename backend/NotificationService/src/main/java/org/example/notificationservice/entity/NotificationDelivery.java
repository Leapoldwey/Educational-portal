package org.example.notificationservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.enums.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "notification_deliveries")
public class NotificationDelivery {
    @Id
    private UUID id;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private NotificationChannel channel;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    @Column(name = "provider_response", columnDefinition = "text")
    private String providerResponse;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "last_attempt_at")
    private Instant lastAttemptAt;
}
