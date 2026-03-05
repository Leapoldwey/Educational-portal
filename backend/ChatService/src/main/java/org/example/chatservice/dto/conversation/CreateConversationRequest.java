package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;
import org.example.chatservice.dto.participant.ParticipantSnapshot;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateConversationRequest(@JsonProperty("participant_ids")
                                        List<UUID> participantIds,
                                        @Size(max = 255, message = "title must be 0-255 characters")
                                        String title,
                                        String type,
                                        Map<UUID, ParticipantSnapshot> snapshots) {}

