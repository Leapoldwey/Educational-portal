package org.example.authservice.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePassword(
        @NotBlank
        @Size(min = 12, max = 254, message = "password must be 12-254 characters")
        @JsonProperty("old_password")
        String oldPassword,
        @NotBlank
        @JsonProperty("new_password")
        @Size(min = 12, max = 254, message = "password must be 12-254 characters")
        String newPassword){}
