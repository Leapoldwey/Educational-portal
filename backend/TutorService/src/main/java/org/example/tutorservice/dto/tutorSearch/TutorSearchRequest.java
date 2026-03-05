package org.example.tutorservice.dto.tutorSearch;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import org.example.tutorservice.enums.SortType;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;

import java.math.BigDecimal;
import java.util.Set;

public record TutorSearchRequest(String query,
                                 @JsonProperty("subject_codes")
                                 Set<String> subjectCodes,
                                 @JsonProperty("subject_names")
                                 Set<String> subjectNames,
                                 @JsonProperty("subject_level")
                                 String subjectLevel,
                                 Set<String> languages,
                                 @JsonProperty("min_hourly_rate")
                                 BigDecimal minHourlyRate,
                                 @JsonProperty("max_hourly_rate")
                                 BigDecimal maxHourlyRate,
                                 @JsonProperty("min_rating")
                                 BigDecimal minRating,
                                 @JsonProperty("min_experience_years")
                                 Integer minExperienceYears,
                                 TutorGrade grade,
                                 TutorGradeStage stage,
                                 String position,
                                 SortType sort,
                                 @NotNull Integer page,
                                 @NotNull Integer size) { }
