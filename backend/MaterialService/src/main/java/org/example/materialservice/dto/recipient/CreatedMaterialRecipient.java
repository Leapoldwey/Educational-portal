package org.example.materialservice.dto.recipient;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record CreatedMaterialRecipient(UUID id,
                                       @JsonProperty("material_id")
                                       UUID materialId,
                                       @JsonProperty("recipient_id")
                                       UUID recipientId,
                                       @JsonProperty("assigned_by_tutor_id")
                                       UUID assignedByTutorId,
                                       @JsonProperty("assigned_at")
                                       Instant assignedAt,
                                       boolean seen) { }
