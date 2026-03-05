package org.example.authservice.dto.role;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatingRole(@JsonProperty("role_name")
                              @NotBlank
                              @Size(min = 6, max = 50, message = "role must be 6-50 characters")
                              String roleName) {}
