package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameConversationDto(@JsonProperty("new_title") @NotBlank @Size(max = 255) String newTitle) {
}
