package org.example.tutorservice.dto.tutorSearch;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record TutorSearchResultDto(
        UUID id,
        @JsonProperty("display_name")
        String displayName,
        @JsonProperty("hourly_rate")
        Double hourlyRate,
        @JsonProperty("avg_rating")
        BigDecimal avgRating,
        @JsonProperty("experience_years")
        Integer experienceYears,
        TutorGrade grade,
        TutorGradeStage stage,
        @JsonProperty("subject_names")
        List<String> subjectNames,
        String city) {}
