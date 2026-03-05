package org.example.authservice.dto.role;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record TransferSuperAdmin(
        @JsonProperty("operator_id")
        UUID operatorId,
        @JsonProperty("target_id")
        UUID targetId) {
}
