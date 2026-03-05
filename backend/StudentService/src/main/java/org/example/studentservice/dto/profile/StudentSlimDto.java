package org.example.studentservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record StudentSlimDto(@JsonProperty("display_name")
                             String displayName,
                             @JsonProperty("avatar_url")
                             String avatarUrl,
                             @JsonProperty("student_id")
                             UUID studentId) { }
