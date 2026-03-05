package org.example.chatservice.service;

import org.example.chatservice.dto.UserProfileDto;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileClient {
    Optional<UserProfileDto> findByUserId(UUID userId);
}
