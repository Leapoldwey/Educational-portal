package org.example.core.schedule;

import java.time.LocalDateTime;
import java.util.UUID;

public record RejectedBookingEvent(UUID id,
                                   UUID studentId,
                                   UUID tutorId,
                                   UUID bookingId,
                                   LocalDateTime startTime) { }
