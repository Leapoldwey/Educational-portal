package org.example.chatservice.dto.participant;

import java.util.UUID;

public record ParticipantRemovedEvent(UUID conversationId,
                                      UUID userId) {}
