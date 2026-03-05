package org.example.scheduleservice.dto.booking;

import java.util.UUID;

public record BookingConfirmedEvent(UUID bookingId) {
}
