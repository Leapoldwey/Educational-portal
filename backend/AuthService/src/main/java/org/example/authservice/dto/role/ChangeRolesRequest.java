package org.example.authservice.dto.role;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record ChangeRolesRequest(@JsonProperty("target_id") UUID targetId,
                                 Set<@NotBlank
                                    @Size(min = 6, max = 50, message = "each role must be 6-50 characters")
                                            String> roles) {
}
