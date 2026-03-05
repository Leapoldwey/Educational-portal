package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record MessageCreatedEvent(@JsonProperty("message_id")
                                  UUID messageId,
                                  @JsonProperty("temp_id")
                                  String tempId) { }
