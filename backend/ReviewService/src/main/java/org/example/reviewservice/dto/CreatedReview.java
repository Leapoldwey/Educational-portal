package org.example.reviewservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record CreatedReview(UUID id,
                            @JsonProperty("tutor_id")
                            UUID tutorId,
                            @JsonProperty("student_id")
                            UUID studentId,
                            @JsonProperty("student_name")
                            String studentName,
                            @JsonProperty("booking_id")
                            UUID bookingId,
                            int rating,
                            String text,
                            boolean visible,
                            @JsonProperty("created_at")
                            Instant createdAt,
                            @JsonProperty("updated_at")
                            Instant updatedAt) { }

