package org.example.tutorservice.dto.credential;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreatedTutorCredential(UUID id,
                                     @JsonProperty("tutor_id")
                                     UUID tutorId,
                                     @Size(max = 100, message = "type must be 0-100 characters")
                                     String type,
                                     @JsonProperty("file_url")
                                     String fileUrl,
                                     @JsonProperty("uploaded_at")
                                     @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                                     LocalDateTime uploadedAt,
                                     boolean verified) { }