package org.example.reviewservice.service;

import org.example.reviewservice.entity.Review;

import java.util.UUID;

public interface ReviewOutboxPublisher {
    void reviewCreated(Review review, UUID userId);

    void reviewUpdated(Review review, UUID userId, int oldRating);

    void reviewDeleted(Review review, UUID userId);
}
