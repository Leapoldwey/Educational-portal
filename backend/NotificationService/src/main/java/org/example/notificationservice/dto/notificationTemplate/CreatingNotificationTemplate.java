package org.example.notificationservice.dto.notificationTemplate;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreatingNotificationTemplate(String code,
                                           String name,
                                           String description,
                                           @JsonProperty("subject_template")
                                           String subjectTemplate,
                                           @JsonProperty("body_template")
                                           String bodyTemplate) { }
