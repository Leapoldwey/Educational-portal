package org.example.notificationservice.dto.notificationTemplate;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record CreatedNotificationTemplate(String id,
                                          String code,
                                          String name,
                                          String description,
                                          @JsonProperty("subject_template")
                                          String subjectTemplate,
                                          @JsonProperty("body_template")
                                          String bodyTemplate,
                                          @JsonProperty("created_at")
                                          Instant createdAt) { }
