package org.example.authservice.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeEmail(@Email
                             @NotBlank
                             @Size(min = 1, max = 254, message = "email must be 1-254 characters")
                             @JsonProperty("new_email")
                             String newEmail){}

