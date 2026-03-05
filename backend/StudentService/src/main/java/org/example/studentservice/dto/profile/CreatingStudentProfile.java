package org.example.studentservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;
import org.example.studentservice.dto.LearningGoalsDto;
import org.example.studentservice.dto.preference.CreatingStudentPreference;

public record CreatingStudentProfile(@JsonProperty("display_name")
                                     @Size(max = 255, message = "displayName must be 0-100 characters")
                                     String displayName,
                                     CreatingStudentPreference preferences,
                                     @JsonProperty("avatar_url")
                                     String avatarUrl,
                                     @Size(max = 32, message = "phone must be 0-32 characters")
                                     String phone,
                                     @Size(max = 64, message = "timezone must be 0-64 characters")
                                     String timezone,
                                     String bio,
                                     @JsonProperty("learning_goals")
                                     LearningGoalsDto learningGoals) { }
