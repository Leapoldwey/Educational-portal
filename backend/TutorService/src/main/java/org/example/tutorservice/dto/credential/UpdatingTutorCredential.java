package org.example.tutorservice.dto.credential;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdatingTutorCredential(@Size(max = 100, message = "type must be 0-100 characters")
                                      String type,
                                      @JsonProperty("attachment_id")
                                      UUID attachmentId) { }
