package org.example.studentservice.dto.profile;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.studentservice.enums.ProfileStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record StudentProfileForSearching(@JsonProperty("display_name")
                                         String displayName,
                                         @JsonProperty("avatar_url")
                                         String avatarUrl,
                                         ProfileStatus status,
                                         @JsonProperty("created_at")
                                         LocalDateTime createdAt,
                                         @JsonProperty("student_id")
                                         UUID studentId
                                         ) { }
