package org.example.supportservice.mapper;

import org.example.supportservice.dto.ticket.CreatedTicket;
import org.example.supportservice.dto.ticket.CreatingTicket;
import org.example.supportservice.dto.ticket.TicketDto;
import org.example.supportservice.entity.Ticket;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TicketMapper {
    Ticket toEntity(CreatingTicket creatingTicket);

    CreatedTicket toCreatedDto(Ticket ticket);

    TicketDto toDto(Ticket ticket);
}
