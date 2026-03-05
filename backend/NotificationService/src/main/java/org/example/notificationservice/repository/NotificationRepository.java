package org.example.notificationservice.repository;

import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    boolean existsBySourceEventTypeAndSourceEventIdAndUserId(String type, UUID eventId, UUID userId);

    @Query("select n from Notification n where n.userId = :userId")
    Page<Notification> findAllByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Modifying
    @Query("""
                update Notification n
                set n.status = :status
                where n.id = :id
                  and (n.status is null or n.status <> :delivered)
            """)

    int updateStatusIfNotDelivered(@Param("id") UUID id,
                                   @Param("status") NotificationStatus status,
                                   @Param("delivered") NotificationStatus delivered);

    @Modifying
    @Query("""
                update Notification n
                set n.status = :status
                where n.id = :id
                  and (
                      select count(d)
                      from NotificationDelivery d
                      where d.notificationId = :id
                        and d.status = :delivered
                  ) = 0
            """)
    int setFailedIfNoChannelDelivered(@Param("id") UUID id,
                                      @Param("status") NotificationStatus status,
                                      @Param("delivered") NotificationStatus delivered);
}
