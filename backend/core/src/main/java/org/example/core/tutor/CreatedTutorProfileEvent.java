package org.example.core.tutor;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreatedTutorProfileEvent(UUID id, UUID tutorId, UUID userId, String displayName, LocalDateTime createdAt) {
}
