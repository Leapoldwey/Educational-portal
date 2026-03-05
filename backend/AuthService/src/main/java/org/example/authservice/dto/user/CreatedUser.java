package org.example.authservice.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record CreatedUser(UUID id, String email, String status, Set<String> roles, @JsonProperty("created_at") LocalDateTime createdAt) {}