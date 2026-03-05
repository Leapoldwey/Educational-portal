package org.example.tutorservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.example.tutorservice.dto.LocationDto;
import org.example.tutorservice.dto.credential.TutorCredentialDto;
import org.example.tutorservice.dto.tutorSubject.TutorSubjectDto;
import org.example.tutorservice.dto.experience.TutorExperienceDto;
import org.example.tutorservice.enums.ProfileStatus;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.validate.annotation.ValidBirthDate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record TutorProfileDto(UUID id,
                              @JsonProperty("user_id")
                              UUID userId,
                              @NotBlank
                              @JsonProperty("display_name")
                              @Size(max = 100, message = "displayName must be 0-100 characters")
                              String displayName,
                              @JsonProperty("avatar_url")
                              String avatarUrl,
                              @ValidBirthDate
                              @JsonProperty("birth_date")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy")
                              LocalDate birthDate,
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
                              @Size(max = 100, message = "location must be 0-100 characters")
                              LocationDto location,
                              @Size(max = 16, message = "sex must be 0-16 characters")
                              String sex,
                              boolean visible,
                              ProfileStatus status,
                              Long views,
                              @JsonProperty("orders_count")
                              Integer ordersCount,
                              List<TutorExperienceDto> experiences,
                              List<TutorCredentialDto> credentials,
                              List<TutorSubjectDto> subjects,
                              @JsonProperty("created_at")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime createdAt,
                              @JsonProperty("updated_at")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime updatedAt) {}
