package org.example.chatservice.mapper;

import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.entity.ConversationParticipant;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ConversationParticipantMapper {
    ParticipantDto toDto(ConversationParticipant conversationParticipant);
}
