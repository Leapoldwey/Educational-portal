package org.example.studentservice.dto.preference;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import org.example.studentservice.dto.PreferredLanguagesDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record UpdatedStudentPreference(UUID id,
                                       @JsonProperty("student_id")
                                       UUID studentId,
                                       @JsonProperty("preferred_languages")
                                       PreferredLanguagesDto preferredLanguages,
                                       @JsonProperty("min_price")
                                       @Digits(integer = 10, fraction = 2, message = "minPrice must be less 10 numbers")
                                       BigDecimal minPrice,
                                       @JsonProperty("max_price")
                                       @Digits(integer = 10, fraction = 2, message = "maxPrice must be less 10 numbers")
                                       BigDecimal maxPrice,
                                       @JsonProperty("created_at")
                                       @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                       LocalDateTime createdAt,
                                       @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                       @JsonProperty("updated_at")
                                       LocalDateTime updatedAt) {
}
