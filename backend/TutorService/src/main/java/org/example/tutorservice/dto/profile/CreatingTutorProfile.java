package org.example.tutorservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.example.tutorservice.dto.LocationDto;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.validate.annotation.ValidBirthDate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreatingTutorProfile(@NotBlank
                                   @JsonProperty("display_name")
                                   @Size(max = 100, message = "displayName must be 0-100 characters")
                                   String displayName,
                                   @ValidBirthDate
                                   @JsonProperty("birth_date")
                                   @JsonFormat(pattern = "dd.MM.yyyy")
                                   LocalDate birthDate,
                                   @JsonProperty("avatar_url")
                                   String avatarUrl,
                                   @Positive
                                   @JsonProperty("experience_years")
                                   Integer experienceYears,
                                   TutorGrade grade,
                                   TutorGradeStage stage,
                                   @Size(max = 2000, message = "bio must be 0-2000 characters")
                                   String bio,
                                   @PositiveOrZero
                                   @JsonProperty("hourly_rate")
                                   BigDecimal hourlyRate,
                                   @Size(max = 50, message = "languages must be 0-50 characters")
                                   List<String> languages,
                                   LocationDto location,
                                   @Size(max = 16, message = "sex must be 0-16 characters")
                                   String sex,
                                   boolean visible) {}
