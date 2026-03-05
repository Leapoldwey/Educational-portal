package org.example.scheduleservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record TutorDto(UUID id,
                       @JsonProperty("display_name")
                       String displayName,
                       @JsonProperty("avatar_url")
                       String avatarUrl) { }