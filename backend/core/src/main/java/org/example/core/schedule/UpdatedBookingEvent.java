package org.example.core.schedule;

import java.time.LocalDateTime;
import java.util.UUID;

public record UpdatedBookingEvent(UUID id,
                                  UUID studentId,
                                  UUID tutorId,
                                  UUID bookingId,
                                  LocalDateTime startTime,
                                  LocalDateTime endTime) { }
