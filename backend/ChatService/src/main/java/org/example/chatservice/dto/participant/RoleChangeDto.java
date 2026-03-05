package org.example.chatservice.dto.participant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleChangeDto(@NotBlank @Size(min = 1, max = 255) String role) {
}
