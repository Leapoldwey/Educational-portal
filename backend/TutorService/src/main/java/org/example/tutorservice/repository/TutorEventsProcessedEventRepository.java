package org.example.tutorservice.repository;

import java.util.UUID;

public interface TutorEventsProcessedEventRepository {
    boolean insertIfNotExists(UUID id, String eventType, UUID aggregateId);
}
