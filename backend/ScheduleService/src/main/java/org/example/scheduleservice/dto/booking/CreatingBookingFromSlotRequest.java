package org.example.scheduleservice.dto.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record CreatingBookingFromSlotRequest(@JsonProperty("slot_instance_id")
                                             UUID slotInstanceId) {}
