package org.example.notificationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.dto.UserDto;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.exception.TransientEmailException;
import org.example.notificationservice.service.client.AuthClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailDeliveryChannel implements DeliveryChannel {
    private final AuthClient authClient;
    private final EmailSenderService emailSenderService;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public DeliveryResult send(Notification notification) {
        String to = getRecipient(notification);

        if (to == null || to.isBlank()) {
            return new DeliveryResult(false, false, "no-recipient-email", null,  0);
        }

        try {
            String providerMessageId = emailSenderService.send(to, notification.getTitle(), notification.getBody());
            return new DeliveryResult(true, false, providerMessageId, null, 1);
        } catch (TransientEmailException te) {
            return new DeliveryResult(false, true, null, te.getMessage(), 1);
        } catch (Exception ex) {
            return new DeliveryResult(false, false, null, ex.getMessage(), 1);
        }
    }

    private String getRecipient(Notification notification) {
        if (notification.getMetadata() != null && notification.getMetadata().get("email") != null) {
            return notification.getMetadata().get("email");
        }
        return authClient.findByUserId(notification.getUserId()).map(UserDto::email).orElse(null);
    }
}









