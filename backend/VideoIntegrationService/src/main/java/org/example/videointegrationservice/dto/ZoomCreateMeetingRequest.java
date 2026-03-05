package org.example.videointegrationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ZoomCreateMeetingRequest(String topic,
                                       int type,
                                       @JsonProperty("start_time")
                                       String startTime,
                                       int duration,
                                       String timezone) { }
