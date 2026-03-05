package org.example.core.review;

import java.time.Instant;
import java.util.UUID;

public record DeletedReviewEvent(UUID eventId,
                                 UUID reviewId,
                                 String eventType,
                                 UUID tutorId,
                                 UUID studentId,
                                 UUID userId,
                                 int rating,
                                 Instant createdAt) { }
