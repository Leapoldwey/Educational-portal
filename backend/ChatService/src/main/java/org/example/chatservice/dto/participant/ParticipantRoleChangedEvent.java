package org.example.chatservice.dto.participant;

import org.example.chatservice.enums.ParticipantRole;

import java.util.UUID;

public record ParticipantRoleChangedEvent(UUID conversationId,
                                          UUID targetUserId,
                                          ParticipantRole oldRole,
                                          ParticipantRole newRole,
                                          UUID actorId) {
}
