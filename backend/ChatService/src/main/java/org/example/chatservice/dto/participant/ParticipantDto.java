package org.example.chatservice.dto.participant;

import java.util.UUID;

public record ParticipantDto(UUID userId,
                             String displayName,
                             String avatarUrl,
                             String role) { }
