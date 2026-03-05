package org.example.chatservice.dto;

import org.example.chatservice.enums.ActorType;

import java.util.UUID;

public record UserProfileDto(UUID userId,
                             String displayName,
                             String avatarUrl,
                             ActorType actorType) { }
