package org.example.videointegrationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ZoomMeetingResponse(String id,
                                  @JsonProperty("join_url")
                                  String joinUrl,
                                  @JsonProperty("start_url")
                                  String startUrl) {}
