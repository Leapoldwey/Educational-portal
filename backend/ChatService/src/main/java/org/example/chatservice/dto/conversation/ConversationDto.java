package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.enums.ConversationType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ConversationDto(UUID id,
                              ConversationType type,
                              String title,
                              List<ParticipantDto> participants,
                              @JsonProperty("last_message")
                              MessageDto lastMessage,
                              @JsonProperty("unread_count")
                              int unreadCount,
                              @JsonProperty("created_at")
                              Instant createdAt,
                              @JsonProperty("updated_at")
                              Instant updatedAt,
                              Map<String, Object> metadata) { }
