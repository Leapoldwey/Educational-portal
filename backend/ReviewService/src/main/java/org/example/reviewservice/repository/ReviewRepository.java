package org.example.reviewservice.repository;

import org.example.reviewservice.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    boolean existsByBookingId(UUID bookingId);

    @Query("select r from Review r where r.tutorId = :tutorId")
    Page<Review> findAllByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select r from Review r where r.studentId = :studentId")
    Page<Review> findAllByStudentId(@Param("studentId") UUID studentId, Pageable pageable);

    boolean existsByStudentIdAndTutorId(UUID studentId, UUID tutorId);

    @Query("select r from Review r where r.status = 'REPORTED'")
    Page<Review> findReviewByStatusReported(Pageable pageable);
}
