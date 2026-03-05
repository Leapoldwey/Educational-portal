package org.example.chatservice.dto.participant;

import java.util.List;
import java.util.UUID;

public record ParticipantsAddedEvent(UUID conversationId,
                                     UUID addedByUserId,
                                     List<UUID> participantUserIds) { }
