package org.example.tutorservice.dto.experience;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdatedTutorExperience(UUID id,
                                     @JsonProperty("tutor_id")
                                     UUID tutorId,
                                     @Size(max = 100, message = "position must be 0-100 characters")
                                     String position,
                                     @Size(max = 255, message = "position must be 0-255 characters")
                                     String organization,
                                     @JsonProperty("start_date")
                                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy")
                                     LocalDate startDate,
                                     @JsonProperty("end_date")
                                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy")
                                     LocalDate endDate,
                                     @Size(max = 2000, message = "position must be 0-2000 characters")
                                     String description,
                                     Integer orderIndex) { }
