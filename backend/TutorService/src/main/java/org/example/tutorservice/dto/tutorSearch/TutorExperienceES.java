package org.example.tutorservice.dto.tutorSearch;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record TutorExperienceES(UUID id,
                                @JsonProperty("tutor_id")
                                UUID tutorId,
                                String position,
                                String organization,
                                String description,
                                @JsonProperty("order_index")
                                Integer orderIndex) {
}