package org.example.notificationservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.notificationTemplate.*;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.mapper.NotificationTemplateMapper;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.example.notificationservice.service.NotificationTemplateService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationTemplateServiceImpl implements NotificationTemplateService {
    private final DynamicCounters counters;
    private final NotificationTemplateMapper notificationTemplateMapper;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Override
    @Transactional
    public CreatedNotificationTemplate save(CreatingNotificationTemplate creatingNotificationTemplate) {
        if (notificationTemplateRepository.existsByCode(creatingNotificationTemplate.code())) {
            throw new BusinessException(
                    ErrorCode.NOTIFICATION_TEMPLATE_ALREADY_EXISTS,
                    creatingNotificationTemplate.code()
            );
        }

        NotificationTemplate notificationTemplate = notificationTemplateMapper.toEntity(creatingNotificationTemplate);
        notificationTemplate.setId(UUID.randomUUID());
        notificationTemplate.setCreatedAt(Instant.now());

        notificationTemplateRepository.save(notificationTemplate);

        counters.counter(
                "notification.template.crud_total",
                Tags.of("operation", "create")
        ).increment();

        return notificationTemplateMapper.toCreatedDto(notificationTemplate);
    }

    @Override
    @Transactional
    public UpdatedNotificationTemplate update(UUID notificationTemplateId,
                                              UpdatingNotificationTemplate updatingNotificationTemplate) {
        NotificationTemplate notificationTemplate = notificationTemplateRepository.findById(notificationTemplateId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, notificationTemplateId));

        notificationTemplateMapper.updateFromDto(updatingNotificationTemplate, notificationTemplate);
        notificationTemplate.setUpdatedAt(Instant.now());

        notificationTemplateRepository.save(notificationTemplate);

        counters.counter(
                "notification.template.crud_total",
                Tags.of("operation", "update")
        ).increment();

        return notificationTemplateMapper.toUpdatedDto(notificationTemplate);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationTemplateDto findById(UUID notificationTemplateId) {
        NotificationTemplate notificationTemplate = notificationTemplateRepository.findById(notificationTemplateId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, notificationTemplateId));

        return notificationTemplateMapper.toDto(notificationTemplate);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationTemplateDto> findAll(Pageable pageable) {
        Page<NotificationTemplate> notificationTemplates = notificationTemplateRepository.findAll(pageable);

        return notificationTemplates.map(notificationTemplateMapper::toDto);
    }

    @Override
    @Transactional
    public void deleteById(UUID notificationTemplateId) {
        if (!notificationTemplateRepository.existsById(notificationTemplateId)) {
            throw new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, notificationTemplateId);
        }

        counters.counter(
                "notification.template.crud_total",
                Tags.of("operation", "delete")
        ).increment();

        notificationTemplateRepository.deleteById(notificationTemplateId);
    }
}











