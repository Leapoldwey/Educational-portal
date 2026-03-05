package org.example.scheduleservice.dto.booking;

import java.util.UUID;

public record BookingCancelledEvent(UUID bookingId) {
}
