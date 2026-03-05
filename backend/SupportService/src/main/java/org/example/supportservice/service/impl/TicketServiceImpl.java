package org.example.supportservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.supportservice.aop.Auditable;
import org.example.supportservice.dto.ticket.*;
import org.example.supportservice.entity.Message;
import org.example.supportservice.entity.Ticket;
import org.example.supportservice.enums.Role;
import org.example.supportservice.enums.TicketStatus;
import org.example.supportservice.exception.BusinessException;
import org.example.supportservice.exception.ErrorCode;
import org.example.supportservice.mapper.TicketMapper;
import org.example.supportservice.metrics.DynamicCounters;
import org.example.supportservice.repository.MessageRepository;
import org.example.supportservice.repository.TicketRepository;
import org.example.supportservice.service.TicketService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {
    private final DynamicCounters counters;
    private final TicketMapper ticketMapper;
    private final TicketRepository ticketRepository;
    private final MessageRepository messageRepository;

    @Override
    @Auditable(action = "CREATED_TICKET", entityType = "Ticket")
    public CreatedTicket createTicket(UUID userId, CreatingTicket creatingTicket) {
        UUID ticketId = UUID.randomUUID();

        Ticket ticket = new Ticket();
        ticket.setId(ticketId);
        ticket.setSubject(creatingTicket.subject());
        ticket.setUserId(userId);
        ticket.setCreatedAt(Instant.now());
        ticket.setStatus(TicketStatus.OPEN);
        ticketRepository.save(ticket);

        Message message = new Message(
                UUID.randomUUID(),
                ticketId,
                userId,
                Role.USER,
                creatingTicket.message(),
                Instant.now()
        );
        messageRepository.save(message);

        counters.counter(
                "support.service.ticket.processed_total",
                Tags.of("entity", "ticket",
                        "operation", "created")
        ).increment();

        return ticketMapper.toCreatedDto(ticket);
    }

    @Override
    public Page<TicketDto> findAllTickets(Pageable pageable) {
        Page<Ticket> tickets = ticketRepository.findAll(pageable);

        return tickets.map(ticketMapper::toDto);
    }

    @Override
    public Page<TicketDto> findTicketsByUserId(UUID userId, Pageable pageable) {
        Page<Ticket> tickets = ticketRepository.findTicketsByUserId(userId, pageable);

        return tickets.map(ticketMapper::toDto);
    }

    @Override
    public Page<TicketDto> findMyTickets(UUID userId, Pageable pageable) {
        Page<Ticket> tickets = ticketRepository.findTicketsByUserId(userId, pageable);

        return tickets.map(ticketMapper::toDto);
    }

    @Override
    public Page<TicketDto> findInProgressTickets(UUID userId, Pageable pageable) {
        Page<Ticket> tickets = ticketRepository.findTicketByAssignedToIdAndStatusInProgress(userId, pageable);

        return tickets.map(ticketMapper::toDto);
    }

    @Override
    public Page<TicketDto> findAllOpenTickets(Pageable pageable) {
        Page<Ticket> tickets = ticketRepository.findOpenTickets(pageable);

        return tickets.map(ticketMapper::toDto);
    }

    @Override
    public TicketDto takeTicket(UUID userId, UUID ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TICKET_NOT_FOUND, ticketId));

        ticket.setAssignedToId(userId);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setUpdatedAt(Instant.now());
        ticketRepository.save(ticket);

        counters.counter(
                "support.service.ticket.processed_total",
                Tags.of("entity", "ticket",
                        "operation", "take")
        ).increment();

        return ticketMapper.toDto(ticket);
    }

    @Override
    public TicketDto closeTicket(UUID userId, UUID ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TICKET_NOT_FOUND, ticketId));

        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setClosedAt(Instant.now());
        ticketRepository.save(ticket);

        counters.counter(
                "support.service.ticket.processed_total",
                Tags.of("entity", "ticket",
                        "operation", "closed")
        ).increment();

        return ticketMapper.toDto(ticket);
    }
}













