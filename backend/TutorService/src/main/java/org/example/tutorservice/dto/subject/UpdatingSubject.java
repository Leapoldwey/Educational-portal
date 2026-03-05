package org.example.tutorservice.dto.subject;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatingSubject(@NotBlank
                              @Size(min = 1, max = 100, message = "name must be 1-100 characters")
                              String name,
                              @NotBlank
                              @Size(min = 1, max = 100, message = "category must be 1-100 characters")
                              String category,
                              @NotBlank
                              @Size(min = 1, max = 2000, message = "description must be 1-2000 characters")
                              String description) { }

