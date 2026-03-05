package org.example.chatservice.mapper;

import org.example.chatservice.dto.attachment.AttachmentInitResponse;
import org.example.chatservice.entity.Attachment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AttachmentMapper {
    AttachmentInitResponse toResponseDto(Attachment attachment);
}
