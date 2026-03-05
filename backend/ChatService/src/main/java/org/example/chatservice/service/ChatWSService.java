package org.example.chatservice.service;

import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.ReadReceiptDto;
import org.example.chatservice.dto.message.SendMessageRequest;
import org.example.chatservice.dto.message.TypingDto;

import java.util.UUID;

public interface ChatWSService {
    MessageDto saveMessage(SendMessageRequest request, UUID userId);

    void markAsRead(ReadReceiptDto readReceiptDto, UUID userId);

    void typing(TypingDto typingDto, UUID userId);
}
