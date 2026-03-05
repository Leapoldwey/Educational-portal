package org.example.studentservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;
import org.example.studentservice.dto.LearningGoalsDto;

import java.time.LocalDateTime;
import java.util.UUID;

public record UpdatedStudentProfile(UUID id,
                                    @JsonProperty("display_name")
                                    @Size(max = 255, message = "displayName must be 0-100 characters")
                                    String displayName,
                                    @JsonProperty("avatar_url")
                                    String avatarUrl,
                                    @Size(max = 32, message = "phone must be 0-32 characters")
                                    String phone,
                                    @Size(max = 64, message = "timezone must be 0-64 characters")
                                    String timezone,
                                    String bio,
                                    @JsonProperty("learning_goals")
                                    LearningGoalsDto learningGoals,
                                    String status,
                                    @JsonProperty("created_at")
                                    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                    LocalDateTime createdAt,
                                    @JsonProperty("updated_at")
                                    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                    LocalDateTime updatedAt) { }
