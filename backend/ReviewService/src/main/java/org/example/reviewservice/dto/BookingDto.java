package org.example.reviewservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record BookingDto(UUID id,
                         @JsonProperty("student_id")
                         UUID studentId,
                         @JsonProperty("tutor_id")
                         UUID tutorId,
                         String status) { }
