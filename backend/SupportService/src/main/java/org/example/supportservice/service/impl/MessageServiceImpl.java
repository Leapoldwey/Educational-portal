package org.example.supportservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.supportservice.aop.Auditable;
import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.dto.message.SendingMessage;
import org.example.supportservice.entity.Message;
import org.example.supportservice.enums.Role;
import org.example.supportservice.mapper.MessageMapper;
import org.example.supportservice.metrics.DynamicCounters;
import org.example.supportservice.repository.MessageRepository;
import org.example.supportservice.service.MessageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final DynamicCounters counters;
    private final MessageMapper messageMapper;
    private final MessageRepository messageRepository;

    @Override
    @Auditable(action = "SENT_MESSAGE", entityType = "Message")
    public MessageDto sendMessage(UUID ticketId, UUID userId, SendingMessage sendingMessage, boolean isAdmin) {
        Message message = new Message();
        message.setId(UUID.randomUUID());
        message.setContent(sendingMessage.content());
        message.setTicketId(ticketId);
        message.setAuthorId(userId);
        message.setAuthorRole(isAdmin ? Role.SUPPORT : Role.USER);
        message.setCreatedAt(Instant.now());
        messageRepository.save(message);

        counters.counter(
                "support.service.message.processed_total",
                Tags.of("entity", "message",
                        "operation", "sent")
        ).increment();

        return messageMapper.toDto(message);
    }

    @Override
    public Page<MessageDto> findAllMessagesByTicket(UUID ticketId, Pageable pageable) {
        Page<Message> messages = messageRepository.findMessageByTicketId(ticketId, pageable);

        return messages.map(messageMapper::toDto);
    }
}











