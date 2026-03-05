package org.example.chatservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.chatservice.dto.message.ReadReceiptDto;
import org.example.chatservice.dto.message.TypingDto;
import org.example.chatservice.dto.message.SendMessageRequest;
import org.example.chatservice.service.ChatWSService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatWSController {
    private final ChatWSService chatWSService;

    @MessageMapping("/chat.sendMessage")
    public void sendMessage(@Valid @Payload SendMessageRequest request,
                            Principal principal) {
        String username = principal.getName();
        UUID userId = UUID.fromString(username);

        chatWSService.saveMessage(request, userId);
    }

    @MessageMapping("/chat.typing")
    public void typing(@Payload TypingDto dto, Principal principal) {
        String username = principal.getName();
        UUID userId = UUID.fromString(username);

        chatWSService.typing(dto, userId);
    }

    @MessageMapping("/chat.read")
    public void read(@Payload ReadReceiptDto dto, Principal principal) {
        String username = principal.getName();
        UUID userId = UUID.fromString(username);

        chatWSService.markAsRead(dto, userId);
    }
}
