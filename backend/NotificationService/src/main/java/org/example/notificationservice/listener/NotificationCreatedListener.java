package org.example.notificationservice.listener;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.NotificationCreatedEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.repository.NotificationRepository;
import org.example.notificationservice.service.NotificationDispatcher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class NotificationCreatedListener {
    private final NotificationRepository notificationRepository;
    private final NotificationDispatcher notificationDispatcher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        Notification notification = notificationRepository.findById(event.notificationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND, event.notificationId()));

        notificationDispatcher.dispatch(notification);
    }
}














