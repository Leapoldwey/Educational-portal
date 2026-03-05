package org.example.studentservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record LearningGoalsDto(@NotEmpty
                               List<@Size(max = 100, message = "subject must be 0-100 characters") String> subjects,
                               @Size(max = 100, message = "level must be 0-100 characters")
                               String level,
                               @Size(max = 100, message = "target must be 0-100 characters")
                               String target,
                               @JsonProperty("lessons_per_week")
                               @Max(value = 100, message = "lessonsPerWeek must be 0-100 characters")
                               Integer lessonsPerWeek) {}
