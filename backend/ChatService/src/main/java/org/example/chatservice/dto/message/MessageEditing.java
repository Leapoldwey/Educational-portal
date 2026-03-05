package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record MessageEditing(@Size(max = 4096, message = "text must be 4096 characters")
                             @JsonProperty("message_text")
                             String messageText) {
}
