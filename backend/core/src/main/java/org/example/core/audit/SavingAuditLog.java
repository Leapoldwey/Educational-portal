package org.example.core.audit;

import java.time.LocalDateTime;
import java.util.UUID;

public record SavingAuditLog(UUID id,
                             UUID auditId,
                             UUID actorId,
                             String action,
                             String entityType,
                             LocalDateTime createdAt,
                             boolean success) {
}
