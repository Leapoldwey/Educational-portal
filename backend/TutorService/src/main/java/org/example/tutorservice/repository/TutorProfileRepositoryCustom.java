package org.example.tutorservice.repository;

import java.util.Map;
import java.util.UUID;

public interface TutorProfileRepositoryCustom {
    void incrementViewsBatch(Map<UUID, Long> deltas);
}
