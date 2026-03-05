package org.example.authservice.dto.role;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RevokeRoleRequest(@JsonProperty("target_id") UUID targetId,
                                @NotBlank
                                   @Size(min = 6, max = 50, message = "role must be 6-50 characters")
                                   @JsonProperty("role_name")
                                   String roleName) {}
