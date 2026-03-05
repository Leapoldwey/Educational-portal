package org.example.supportservice.mapper;

import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.entity.Message;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MessageMapper {
    MessageDto toDto(Message message);
}
