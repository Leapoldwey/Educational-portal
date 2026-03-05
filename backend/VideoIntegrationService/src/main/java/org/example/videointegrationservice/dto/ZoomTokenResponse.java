package org.example.videointegrationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ZoomTokenResponse(@JsonProperty("access_token")
                         String accessToken,
                         @JsonProperty("token_type")
                         String tokenType,
                         @JsonProperty("expires_in")
                         long expiresIn) {}
