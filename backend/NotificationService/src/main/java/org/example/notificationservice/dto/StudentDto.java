package org.example.notificationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record StudentDto(UUID id,
                         @JsonProperty("display_name")
                         String displayName,
                         @JsonProperty("avatar_url")
                         String avatarUrl,
                         @JsonProperty("user_id")
                         UUID userId) { }