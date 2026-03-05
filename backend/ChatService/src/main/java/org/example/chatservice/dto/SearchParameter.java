package org.example.chatservice.dto;

import jakarta.validation.constraints.Size;

public record SearchParameter(@Size(min = 3, max = 255) String parameter) {
}
