package org.example.videointegrationservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.audit.SavingAuditLog;
import org.example.videointegrationservice.entity.AuditLog;
import org.example.videointegrationservice.repository.AuditLogRepository;
import org.example.videointegrationservice.service.AuditService;
import org.example.videointegrationservice.service.OutboxPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private final OutboxPublisher outboxPublisher;
    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID actorId, String action, String entityType, Map<String,Object> details) {
        try {
            UUID auditId = UUID.randomUUID();

            AuditLog audit = new AuditLog();
            audit.setId(UUID.randomUUID());
            audit.setAction(action);
            audit.setEntityType(entityType);
            audit.setCreatedAt(LocalDateTime.now());
            audit.setDetails(details);

            auditLogRepository.save(audit);

            boolean success = details.get("success") != null ? (Boolean) details.get("success") : false;
            outboxPublisher.saveAudit(new SavingAuditLog(
                    UUID.randomUUID(),
                    auditId,
                    actorId,
                    action,
                    entityType,
                    audit.getCreatedAt(),
                    success
            ));
        } catch (Exception e) {
            log.warn("Failed to persist audit log: {}", e.getMessage(), e);
        }
    }
}
