package org.example.reviewservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.reviewservice.dto.*;
import org.example.reviewservice.entity.Review;
import org.example.reviewservice.exception.BusinessException;
import org.example.reviewservice.mapper.ReviewMapper;
import org.example.reviewservice.metrics.DynamicCounters;
import org.example.reviewservice.repository.ReviewRepository;
import org.example.reviewservice.repository.TutorRatingAggregateRepository;
import org.example.reviewservice.service.ReviewOutboxPublisher;
import org.example.reviewservice.service.client.BookingClient;
import org.example.reviewservice.service.client.StudentClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private StudentClient studentClient;
    @Mock
    private BookingClient bookingClient;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private ReviewOutboxPublisher reviewOutboxPublisher;
    @Mock
    private TutorRatingAggregateServiceImpl aggregateService;
    @Mock
    private TutorRatingAggregateRepository tutorRatingAggregateRepository;
    @Mock
    private io.micrometer.core.instrument.Counter counter;

    @InjectMocks
    private ReviewServiceImpl service;

    private UUID reviewId;
    private UUID bookingId;
    private UUID tutorId;
    private UUID studentId;
    private UUID userId;

    @BeforeEach
    void init() {
        reviewId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        userId = UUID.randomUUID();
    }

    @Test
    void save_validData_created() {
        //given
        CreatingReview creating = new CreatingReview(
                tutorId,
                bookingId,
                5,
                "text",
                true
        );
        StudentDto studentDto = new StudentDto(studentId, "Ivan", "url");
        BookingDto bookingDto = new BookingDto(bookingId, studentId, tutorId, "COMPLETED");
        Review review = new Review();
        review.setTutorId(tutorId);
        review.setRating(5);
        CreatedReview createdReview = new CreatedReview(
                reviewId,
                tutorId,
                studentId,
                "Ivan",
                bookingId,
                5,
                "text",
                true,
                Instant.now(),
                Instant.now()
        );
        when(studentClient.findByUserId(userId)).thenReturn(Optional.of(studentDto));
        when(reviewRepository.existsByBookingId(bookingId)).thenReturn(false);
        when(reviewRepository.existsByStudentIdAndTutorId(studentId, tutorId)).thenReturn(false);
        when(bookingClient.getBooking(bookingId)).thenReturn(Optional.of(bookingDto));
        when(reviewMapper.toEntity(creating)).thenReturn(review);
        when(reviewMapper.toCreatedDto(any())).thenReturn(createdReview);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedReview result = service.save(creating, userId);

        //then
        assertThat(result).isEqualTo(createdReview);
        verify(reviewRepository).save(any());
        verify(tutorRatingAggregateRepository).upsertIncrement(tutorId, 5);
        verify(aggregateService).evict(tutorId);
        verify(reviewOutboxPublisher).reviewCreated(any(), eq(userId));
    }

    @Test
    void save_studentNotFound_throwException() {
        //given
        when(studentClient.findByUserId(userId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> service.save(mock(CreatingReview.class), userId));
    }

    @Test
    void save_reviewAlreadyExistsByBooking_throwException() {
        //given
        CreatingReview creating = new CreatingReview(
                tutorId,
                bookingId,
                5,
                "text",
                true
        );
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "Ivan", "url")));
        when(reviewRepository.existsByBookingId(bookingId)).thenReturn(true);

        // when / then
        assertThrows(BusinessException.class, () -> service.save(creating, userId));
    }

    @Test
    void update_validOwner_updated() {
        //given
        UpdatingReview updating = new UpdatingReview(4, "new", false);
        Review review = new Review();
        review.setId(reviewId);
        review.setStudentId(studentId);
        review.setTutorId(tutorId);
        review.setRating(5);
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "Ivan", "url")));
        when(reviewMapper.toUpdatedDto(review)).thenReturn(new UpdatedReview(
                reviewId,
                tutorId,
                studentId,
                bookingId,
                4,
                "new",
                true,
                Instant.now(),
                Instant.now()
        ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedReview result = service.update(reviewId, userId, updating, false);

        //then
        assertThat(result.id()).isEqualTo(reviewId);
        verify(tutorRatingAggregateRepository)
                .updateOnRatingChange(tutorId, 5, 4);
        verify(reviewOutboxPublisher)
                .reviewUpdated(review, userId, 5);
    }

    @Test
    void update_notOwnerAndNotAdmin_throwException() {
        //given
        Review review = new Review();
        review.setStudentId(UUID.randomUUID());
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "Ivan", "url")));

        //when / then
        assertThrows(BusinessException.class, () -> service.update(reviewId, userId, mock(UpdatingReview.class), false));
    }

    @Test
    void findById_found_returnDto() {
        //given
        Review review = new Review();
        ReviewDto dto = mock(ReviewDto.class);
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewMapper.toDto(review)).thenReturn(dto);

        //when
        ReviewDto result = service.findById(reviewId);

        //then
        assertThat(result).isEqualTo(dto);
    }

    @Test
    void deleteById_validOwner_deleted() {
        //given
        Review review = new Review();
        review.setStudentId(studentId);
        review.setTutorId(tutorId);
        review.setRating(5);
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(studentClient.findByUserId(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "Ivan", "uirl")));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.deleteById(reviewId, userId, false);

        //then
        assertThat(review.isVisible()).isFalse();
        verify(tutorRatingAggregateRepository)
                .decrementOnDelete(tutorId, 5);
        verify(tutorRatingAggregateRepository)
                .deleteAggregateIfZero(tutorId);
        verify(reviewOutboxPublisher)
                .reviewDeleted(review, userId);
    }

    @Test
    void findAll_returnsMappedPage() {
        //given
        Review review = new Review();
        ReviewDto dto = mock(ReviewDto.class);
        Page<Review> page = new PageImpl<>(List.of(review));
        when(reviewRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(reviewMapper.toDto(review)).thenReturn(dto);

        //when
        Page<ReviewDto> result = service.findAll(PageRequest.of(0, 1));

        //then
        assertThat(result.getContent().size()).isEqualTo(1);
    }
}