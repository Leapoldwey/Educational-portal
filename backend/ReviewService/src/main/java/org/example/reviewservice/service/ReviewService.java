package org.example.reviewservice.service;

import org.example.reviewservice.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ReviewService {
    CreatedReview save(CreatingReview creatingReview, UUID userId);

    UpdatedReview update(UUID reviewId, UUID userId, UpdatingReview updatingReview, boolean isAdmin);

    ReviewDto findById(UUID id);

    void reportReview(UUID userId, UUID reviewId);

    void verifiyReview(UUID userId, UUID reviewId);

    Page<ReviewDto> findAllReviewsWithReported(Pageable pageable);

    Page<ReviewDto> findAllByTutorId(UUID tutorId, Pageable pageable);

    Page<ReviewDto> findAllByStudentId(UUID studentId, Pageable pageable);

    Page<ReviewDto> findAll(Pageable pageable);

    void deleteById(UUID reviewId, UUID userId, boolean isAdmin);
}
