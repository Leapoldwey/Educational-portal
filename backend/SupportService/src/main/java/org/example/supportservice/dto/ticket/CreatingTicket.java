package org.example.supportservice.dto.ticket;

import jakarta.validation.constraints.Size;

public record CreatingTicket(@Size(max = 255, message = "subject must be 0-255 characters") String subject,
                             @Size(max = 4000, message = "message must be 0-4000 characters") String message) { }
