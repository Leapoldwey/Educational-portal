package org.example.notificationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record TutorDto(UUID id,
                       @JsonProperty("user_id")
                       UUID userId,
                       @NotBlank
                       @JsonProperty("display_name")
                       String displayName) {
}
