package org.example.studentservice.dto.preference;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import org.example.studentservice.dto.PreferredLanguagesDto;

import java.math.BigDecimal;

public record UpdatingStudentPreference(@JsonProperty("preferred_languages")
                                        PreferredLanguagesDto preferredLanguages,
                                        @JsonProperty("min_price")
                                        @Digits(integer = 10, fraction = 2, message = "minPrice must be less 10 numbers")
                                        BigDecimal minPrice,
                                        @JsonProperty("max_price")
                                        @Digits(integer = 10, fraction = 2, message = "maxPrice must be less 10 numbers")
                                        BigDecimal maxPrice) {
}
