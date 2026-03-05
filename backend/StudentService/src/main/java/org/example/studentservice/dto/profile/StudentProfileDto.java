package org.example.studentservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.studentservice.dto.LearningGoalsDto;
import org.example.studentservice.dto.preference.StudentPreferenceDto;

import java.time.LocalDateTime;
import java.util.UUID;

public record StudentProfileDto(UUID id,
                                @JsonProperty("user_id")
                                UUID userId,
                                @JsonProperty("display_name")
                                String displayName,
                                StudentPreferenceDto preferences,
                                @JsonProperty("avatar_url")
                                String avatarUrl,
                                String phone,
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
                                LocalDateTime updatedAt) {
}
