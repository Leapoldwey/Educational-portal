package org.example.chatservice.service;

import org.example.chatservice.dto.attachment.AttachmentInitRequest;
import org.example.chatservice.dto.attachment.AttachmentCompleteRequest;
import org.example.chatservice.dto.attachment.AttachmentCompleteResponse;
import org.example.chatservice.dto.attachment.AttachmentInitResponse;

import java.util.UUID;

public interface AttachmentService {
    AttachmentInitResponse initFile(UUID userId, UUID conversationId, AttachmentInitRequest request);

    AttachmentCompleteResponse completeInitFile(UUID userId, AttachmentCompleteRequest request);
}
