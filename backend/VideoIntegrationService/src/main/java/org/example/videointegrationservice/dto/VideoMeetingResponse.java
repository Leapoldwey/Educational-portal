package org.example.videointegrationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VideoMeetingResponse(@JsonProperty("join_url") String joinUrl) {
}
