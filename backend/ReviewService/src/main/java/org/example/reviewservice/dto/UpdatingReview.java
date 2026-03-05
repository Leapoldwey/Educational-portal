package org.example.reviewservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdatingReview(@Min(1) @Max(5)
                             int rating,
                             @Size(max = 2000, message = "text must be 0-2000 characters")
                             String text,
                             boolean visible) { }
