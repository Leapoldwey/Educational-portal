package org.example.notificationservice.service;

import org.example.notificationservice.dto.notificationTemplate.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationTemplateService {
    CreatedNotificationTemplate save(CreatingNotificationTemplate creatingNotificationTemplate);

    UpdatedNotificationTemplate update(UUID notificationTemplateId,
                                       UpdatingNotificationTemplate updatingNotificationTemplate);

    NotificationTemplateDto findById(UUID notificationTemplateId);

    Page<NotificationTemplateDto> findAll(Pageable pageable);

    void deleteById(UUID notificationTemplateId);
}
