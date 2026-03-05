package org.example.supportservice.service;

import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.dto.message.SendingMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface MessageService {
    MessageDto sendMessage(UUID ticketId, UUID userId, SendingMessage sendingMessage, boolean isAdmin);

    Page<MessageDto> findAllMessagesByTicket(UUID ticketId, Pageable pageable);
}
