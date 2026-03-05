package org.example.authservice.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmPasswordReset(String token,
                                   @NotBlank
                                       @Size(min = 12, max = 254, message = "password must be 12-254 characters")
                                       String newPassword) {}
