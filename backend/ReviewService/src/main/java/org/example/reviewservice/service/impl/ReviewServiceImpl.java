package org.example.reviewservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.reviewservice.aop.Auditable;
import org.example.reviewservice.dto.*;
import org.example.reviewservice.entity.Review;
import org.example.reviewservice.enums.ReviewStatus;
import org.example.reviewservice.exception.BusinessException;
import org.example.reviewservice.exception.ErrorCode;
import org.example.reviewservice.mapper.ReviewMapper;
import org.example.reviewservice.metrics.DynamicCounters;
import org.example.reviewservice.repository.ReviewRepository;
import org.example.reviewservice.repository.TutorRatingAggregateRepository;
import org.example.reviewservice.service.ReviewOutboxPublisher;
import org.example.reviewservice.service.ReviewService;
import org.example.reviewservice.service.client.BookingClient;
import org.example.reviewservice.service.client.StudentClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {
    private final DynamicCounters counters;
    private final ReviewMapper reviewMapper;
    private final StudentClient studentClient;
    private final BookingClient bookingClient;
    public final ReviewRepository reviewRepository;
    private final ReviewOutboxPublisher reviewOutboxPublisher;
    private final TutorRatingAggregateServiceImpl aggregateService;
    private final TutorRatingAggregateRepository tutorRatingAggregateRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_REVIEW", entityType = "Review")
    public CreatedReview save(CreatingReview creatingReview, UUID userId) {
        StudentDto studentDto = studentClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

        if (reviewRepository.existsByBookingId(creatingReview.bookingId())) {
            throw new BusinessException(ErrorCode.REVIEW_ALREADY_EXISTS);
        }

        if (reviewRepository.existsByStudentIdAndTutorId(studentDto.id(), creatingReview.tutorId())) {
            throw new BusinessException(ErrorCode.REVIEW_ALREADY_EXISTS);
        }

        verifyBookingBelongsToStudentAndCompleted(creatingReview.bookingId(), studentDto.id());

        Review review = reviewMapper.toEntity(creatingReview);
        review.setId(UUID.randomUUID());
        review.setStudentId(studentDto.id());
        review.setStudentName(studentDto.displayName());
        review.setCreatedAt(Instant.now());

        reviewRepository.save(review);

        tutorRatingAggregateRepository.upsertIncrement(creatingReview.tutorId(), creatingReview.rating());

        aggregateService.evict(creatingReview.tutorId());

        reviewOutboxPublisher.reviewCreated(review, userId);

        counters.counter(
                "review.service.review.processed_total",
                Tags.of("entity", "review",
                        "operation", "created")
        ).increment();

        return reviewMapper.toCreatedDto(review);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATED_REVIEW", entityType = "Review")
    public UpdatedReview update(UUID reviewId, UUID userId, UpdatingReview updatingReview, boolean isAdmin) {
        Review existing = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));

        StudentDto studentDto = studentClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

        if (!existing.getStudentId().equals(studentDto.id()) && !isAdmin) {
            throw new BusinessException(ErrorCode.YOU_CANT_CHANGE_IT);
        }

        int oldRating = existing.getRating();

        reviewMapper.updatingFromDto(updatingReview, existing);
        existing.setUpdatedAt(Instant.now());

        tutorRatingAggregateRepository.updateOnRatingChange(
                existing.getTutorId(),
                oldRating,
                updatingReview.rating()
        );

        reviewRepository.save(existing);

        aggregateService.evict(existing.getTutorId());

        reviewOutboxPublisher.reviewUpdated(existing, userId, oldRating);

        counters.counter(
                "review.service.review.processed_total",
                Tags.of("entity", "review",
                        "operation", "updated")
        ).increment();

        return reviewMapper.toUpdatedDto(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewDto findById(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));

        return reviewMapper.toDto(review);
    }

    @Override
    @Auditable(action = "REPORTED_REVIEW", entityType = "Review")
    public void reportReview(UUID userId, UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND, reviewId));

        review.setStatus(ReviewStatus.REPORTED);
        reviewRepository.save(review);
    }

    @Override
    @Auditable(action = "VERIFIED_REVIEW", entityType = "Review")
    public void verifiyReview(UUID userId, UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND, reviewId));

        review.setStatus(ReviewStatus.VERIFIED);
        reviewRepository.save(review);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewDto> findAllReviewsWithReported(Pageable pageable) {
        Page<Review> reviews = reviewRepository.findReviewByStatusReported(pageable);

        return reviews.map(reviewMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewDto> findAllByTutorId(UUID tutorId, Pageable pageable) {
        Page<Review> reviews = reviewRepository.findAllByTutorId(tutorId, pageable);

        return reviews.map(reviewMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewDto> findAllByStudentId(UUID studentId, Pageable pageable) {
        Page<Review> reviews = reviewRepository.findAllByStudentId(studentId, pageable);

        return reviews.map(reviewMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewDto> findAll(Pageable pageable) {
        Page<Review> reviews = reviewRepository.findAll(pageable);
        
        return reviews.map(reviewMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_REVIEW", entityType = "Review")
    public void deleteById(UUID reviewId, UUID userId, boolean isAdmin) {
        Review existing = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));

        UUID studentId = studentClient.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND))
                .id();

        if (!existing.getStudentId().equals(studentId) && !isAdmin) {
            throw new BusinessException(ErrorCode.YOU_CANT_CHANGE_IT);
        }
        existing.setVisible(false);

        reviewRepository.save(existing);

        tutorRatingAggregateRepository.decrementOnDelete(existing.getTutorId(), existing.getRating());
        tutorRatingAggregateRepository.deleteAggregateIfZero(existing.getTutorId());

        aggregateService.evict(existing.getTutorId());

        reviewOutboxPublisher.reviewDeleted(existing, userId);

        counters.counter(
                "review.service.review.processed_total",
                Tags.of("entity", "review",
                        "operation", "deleted")
        ).increment();
    }

    private void verifyBookingBelongsToStudentAndCompleted(UUID bookingId, UUID studentId) {
        BookingDto booking = bookingClient.getBooking(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        if (!Objects.requireNonNull(booking).studentId().equals(studentId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED_FOR_THIS_BOOKING);
        }

        if (!Set.of("CONFIRMED", "COMPLETED").contains(booking.status())) {
            throw new BusinessException(ErrorCode.BOOKING_IS_NOT_COMPLETED, booking.status());
        }
    }
}
