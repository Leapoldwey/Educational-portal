package org.example.tutorservice.dto.subject;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

public record UpdatedSubject (UUID id,
                             String code,
                             String name,
                             String category,
                             String description,
                              @JsonProperty("created_at")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime createdAt,
                              @JsonProperty("updated_at")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd.MM.yyyy HH:mm")
                              LocalDateTime updatedAt) { }

