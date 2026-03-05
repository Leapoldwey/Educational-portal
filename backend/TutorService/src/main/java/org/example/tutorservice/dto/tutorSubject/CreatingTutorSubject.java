package org.example.tutorservice.dto.tutorSubject;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatingTutorSubject(@JsonProperty("subject_id")
                                   UUID subjectId,
                                   @Size(max = 100, message = "subjectLevel must be 0-100 characters")
                                   String level,
                                   @JsonProperty("hourly_rate")
                                   @Digits(integer = 8, fraction = 2, message = "hourlyRate must be less 9 numbers")
                                   BigDecimal hourlyRate,
                                   @Size(max = 1000, message = "note must be 0-1000 characters")
                                   String note,
                                   @JsonProperty("is_active")
                                   Boolean isActive) { }
