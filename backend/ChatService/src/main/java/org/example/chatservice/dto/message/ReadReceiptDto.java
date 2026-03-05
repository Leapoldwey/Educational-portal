package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record ReadReceiptDto(@JsonProperty("conversation_id")
                             UUID conversationId,
                             @JsonProperty("message_id")
                             UUID messageId,
                             @JsonProperty("user_id")
                             UUID userId) { }
