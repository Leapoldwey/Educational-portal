package org.example.notificationservice.dto.notificationTemplate;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record UpdatingNotificationTemplate(@Size(max = 255, message = "code must be 0-255 characters")
                                           String code,
                                           @Size(max = 255, message = "name must be 0-255 characters")
                                           String name,
                                           @Size(max = 4096, message = "description must be 0-4096 characters")
                                           String description,
                                           @JsonProperty("subject_template")
                                           @Size(max = 255, message = "subjectTemplate must be 0-255 characters")
                                           String subjectTemplate,
                                           @Size(max = 4096, message = "bodyTemplate must be 0-4096 characters")
                                           @JsonProperty("body_template")
                                           String bodyTemplate) { }
