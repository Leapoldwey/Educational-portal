package org.example.chatservice.service;

import org.example.chatservice.dto.participant.AddParticipantRequest;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.enums.ParticipantRole;

import java.util.List;
import java.util.UUID;

public interface ParticipantService {
    List<ParticipantDto> addParticipant(UUID conversationId,
                                        UUID userId,
                                        AddParticipantRequest addParticipantRequest);

    void changeParticipantRole(UUID conversationId, UUID actorId, UUID targetUserId, ParticipantRole newRole);

    void removeParticipant(UUID conversationId,
                           UUID adminId,
                           UUID targetUserId);
}
