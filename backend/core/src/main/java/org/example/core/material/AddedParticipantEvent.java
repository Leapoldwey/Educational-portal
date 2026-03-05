package org.example.core.material;

import java.time.Instant;
import java.util.UUID;

public record AddedParticipantEvent(UUID id, UUID tutorId, UUID studentId, String title, UUID materialId, Instant assignedAt) {
}
