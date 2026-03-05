package org.example.tutorservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

public record ReviewDto(@JsonProperty("tutor_id")
                        UUID tutorId,
                        @JsonProperty("avg_rating")
                        BigDecimal avgRating,
                        @JsonProperty("reviews_count")
                        int reviewsCount) { }
