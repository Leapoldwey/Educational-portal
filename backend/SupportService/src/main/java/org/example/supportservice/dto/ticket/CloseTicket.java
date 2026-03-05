package org.example.supportservice.dto.ticket;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record CloseTicket(@JsonProperty("ticket_id") UUID ticketId) {
}
