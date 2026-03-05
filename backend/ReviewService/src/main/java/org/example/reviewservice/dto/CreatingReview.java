package org.example.reviewservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.util.UUID;


public record CreatingReview(@NotNull
                             @JsonProperty("tutor_id")
                             UUID tutorId,
                             @NotNull
                             @JsonProperty("booking_id")
                             UUID bookingId,
                             @Min(1) @Max(5)
                             int rating,
                             @Size(max = 2000, message = "text must be 0-2000 characters")
                             String text,
                             boolean visible) { }