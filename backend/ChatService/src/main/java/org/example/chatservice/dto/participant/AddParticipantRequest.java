package org.example.chatservice.dto.participant;

import java.util.Map;
import java.util.UUID;

public record AddParticipantRequest(Map<UUID, ParticipantSnapshot> participants) {
}
