package org.example.materialservice.dto.recipient;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatingMaterialRecipient(@JsonProperty("material_id") UUID materialId,
                                        @JsonProperty("recipient_ids")
                                        @Size(max = 50, message = "should be no more than 50 recipients")
                                        List<@NotNull UUID> recipientIds) {}
