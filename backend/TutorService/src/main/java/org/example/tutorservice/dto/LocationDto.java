package org.example.tutorservice.dto;

import jakarta.validation.constraints.Size;

public record LocationDto(@Size(max = 100, message = "city must be 0-100 characters")
                          String city,
                          @Size(max = 100, message = "region must be 0-100 characters")
                          String region,
                          @Size(max = 100, message = "country must be 0-100 characters")
                          String country,
                          Double lat,
                          Double lng) {
}
