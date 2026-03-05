package org.example.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Signin(@NotBlank
                     @Email
                     @Size(min = 1, max = 254, message = "email must be 1-254 characters")
                     String email,
                     @NotBlank
                     @Size(min = 12, max = 254, message = "password must be 12-254 characters")
                     String password) {
}
