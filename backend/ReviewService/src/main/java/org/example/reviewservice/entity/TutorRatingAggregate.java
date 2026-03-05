package org.example.reviewservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tutor_rating_aggregates")
public class TutorRatingAggregate {
    @Id
    @Column(name = "tutor_id")
    private UUID tutorId;

    @Column(name = "avg_rating", precision = 3, scale = 2)
    private BigDecimal avgRating;

    @Column(name = "reviews_count")
    private int reviewsCount;

    @Column(name = "last_updated")
    private Instant lastUpdated;
}
