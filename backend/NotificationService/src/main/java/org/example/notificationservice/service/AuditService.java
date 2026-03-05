package org.example.notificationservice.service;

import java.util.Map;
import java.util.UUID;

public interface AuditService {
    void log(UUID actorId, String action, String entityType, Map<String,Object> details);
}
