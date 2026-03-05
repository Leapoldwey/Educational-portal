package org.example.core.material;

import java.time.Instant;
import java.util.UUID;

public record RemovedParticipantEvent(UUID id, UUID tutorId, UUID studentId, String title, Instant removedAt) {
}
