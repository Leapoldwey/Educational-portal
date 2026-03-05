package org.example.reviewservice.repository;

import org.example.reviewservice.entity.TutorRatingAggregate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TutorRatingAggregateRepository extends JpaRepository<TutorRatingAggregate, UUID> {
    Optional<TutorRatingAggregate> findByTutorId(UUID tutorId);
    
    @Modifying
   @Query(value = """
    INSERT INTO tutor_rating_aggregates (tutor_id, avg_rating, reviews_count)
    VALUES (:tutorId, :rating, 1)
    ON CONFLICT (tutor_id)
    DO UPDATE SET
        avg_rating =
          ((tutor_rating_aggregates.avg_rating * tutor_rating_aggregates.reviews_count + EXCLUDED.avg_rating)
          / (tutor_rating_aggregates.reviews_count + 1)),
        reviews_count = tutor_rating_aggregates.reviews_count + 1
    """, nativeQuery = true)
    void upsertIncrement(@Param("tutorId") UUID tutorId, @Param("rating") int rating);

    @Modifying
    @Query("update TutorRatingAggregate a " +
            "set a.avgRating = (a.avgRating * a.reviewsCount - :oldRating + :newRating) / a.reviewsCount, " +
            "a.lastUpdated = CURRENT_TIMESTAMP " +
            "where a.tutorId = :tutorId")
    void updateOnRatingChange(@Param("tutorId") UUID tutorId,
                              @Param("oldRating") int oldRating,
                              @Param("newRating") int newRating);

    @Modifying
    @Query("update TutorRatingAggregate a " +
            "set a.avgRating = (a.avgRating * a.reviewsCount - :oldRating) / (a.reviewsCount - 1), " +
            "a.reviewsCount = a.reviewsCount - 1, " +
            "a.lastUpdated = CURRENT_TIMESTAMP " +
            "where a.tutorId = :tutorId and a.reviewsCount > 1")
    void decrementOnDelete(@Param("tutorId") UUID tutorId, @Param("oldRating") int oldRating);

    @Modifying
    @Query(value = "DELETE FROM TutorRatingAggregate a WHERE a.tutorId = :tutorId AND a.reviewsCount <= 1")
    void deleteAggregateIfZero(@Param("tutorId") UUID tutorId);
}
