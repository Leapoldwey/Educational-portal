package org.example.reviewservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.core.review.CreatedReviewEvent;
import org.example.core.review.DeletedReviewEvent;
import org.example.core.review.UpdatedReviewEvent;
import org.example.reviewservice.entity.OutboxEvent;
import org.example.reviewservice.entity.Review;
import org.example.reviewservice.repository.OutboxEventRepository;
import org.example.reviewservice.service.ReviewOutboxPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewOutboxPublisherImpl implements ReviewOutboxPublisher {
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    @Override
    public void reviewCreated(Review review, UUID userId) {
        UUID eventId = UUID.randomUUID();

        CreatedReviewEvent event = new CreatedReviewEvent(
                eventId,
                review.getId(),
                "CREATED_REVIEW",
                review.getTutorId(),
                review.getStudentId(),
                userId,
                review.getRating(),
                review.getCreatedAt()
        );

        Map<String, Object> payload = objectMapper.convertValue(event, new TypeReference<>() {});

        outboxEventRepository.save(
                new OutboxEvent(
                        eventId,
                        "review",
                        review.getId(),
                        "review.created",
                        payload,
                        LocalDateTime.now()
        ));
    }

    @Override
    public void reviewUpdated(Review review, UUID userId, int oldRating) {
        UUID eventId = UUID.randomUUID();

        UpdatedReviewEvent event = new UpdatedReviewEvent(
                eventId,
                review.getId(),
                "UPDATED_REVIEW",
                review.getTutorId(),
                review.getStudentId(),
                userId,
                review.getRating(),
                oldRating,
                review.getCreatedAt()
        );

        Map<String, Object> payload = objectMapper.convertValue(event, new TypeReference<>() {});

        outboxEventRepository.save(
                new OutboxEvent(
                        eventId,
                        "review",
                        review.getId(),
                        "review.updated",
                        payload,
                        LocalDateTime.now()
                ));
    }

    @Override
    public void reviewDeleted(Review review, UUID userId) {
        UUID eventId = UUID.randomUUID();

        DeletedReviewEvent event = new DeletedReviewEvent(
                eventId,
                review.getId(),
                "DELETED_REVIEW",
                review.getTutorId(),
                review.getStudentId(),
                userId,
                review.getRating(),
                review.getCreatedAt()
        );

        Map<String, Object> payload = objectMapper.convertValue(event, new TypeReference<>() {});

        outboxEventRepository.save(
                new OutboxEvent(
                        eventId,
                        "review",
                        review.getId(),
                        "review.deleted",
                        payload,
                        LocalDateTime.now()
                ));
    }
}
