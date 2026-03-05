package org.example.studentservice.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PreferredLanguagesDto(@NotEmpty
                                    List<@Size(
                                            max = 100,
                                            message = "languages must be 0-100 characters") String> languages) { }
