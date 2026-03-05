package org.example.reviewservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TutorRatingAggregateDto(@JsonProperty("tutor_id")
                                      UUID tutorId,
                                      @JsonProperty("avg_rating")
                                      BigDecimal avgRating,
                                      @JsonProperty("reviews_count")
                                      int reviewsCount,
                                      @JsonProperty("last_updated")
                                      Instant lastUpdated) { }
