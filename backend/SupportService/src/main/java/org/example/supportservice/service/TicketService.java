package org.example.supportservice.service;

import org.example.supportservice.dto.ticket.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TicketService {
    CreatedTicket createTicket(UUID userId, CreatingTicket ticket);

    Page<TicketDto> findAllTickets(Pageable pageable);

    Page<TicketDto> findTicketsByUserId(UUID userId, Pageable pageable);

    Page<TicketDto> findMyTickets(UUID userId, Pageable pageable);

    Page<TicketDto> findInProgressTickets(UUID userId, Pageable pageable);

    Page<TicketDto> findAllOpenTickets(Pageable pageable);

    TicketDto takeTicket(UUID userId, UUID ticketId);

    TicketDto closeTicket(UUID userId, UUID ticketId);
}
