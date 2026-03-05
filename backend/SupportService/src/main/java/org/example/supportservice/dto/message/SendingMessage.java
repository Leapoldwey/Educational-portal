package org.example.supportservice.dto.message;

import jakarta.validation.constraints.Size;

public record SendingMessage(@Size(max = 4000, message = "content must be 0-4000 characters") String content) { }
