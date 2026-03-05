package org.example.scheduleservice.dto.video;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VideoMeetingResponse(@JsonProperty("join_url") String joinUrl) {}
