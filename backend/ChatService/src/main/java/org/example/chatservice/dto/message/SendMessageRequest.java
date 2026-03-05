package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SendMessageRequest(@JsonProperty("conversation_id")
                                 UUID conversationId,
                                 @Size(max = 4096, message = "content must be 0-4096 characters")
                                 String content,
                                 @JsonProperty("temp_id")
                                 String tempId,
                                 @JsonProperty("attachment_keys")
                                 List<UUID> attachmentKeys) { }
