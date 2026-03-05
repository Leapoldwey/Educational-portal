package org.example.chatservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.dto.participant.ParticipantRemovedEvent;
import org.example.chatservice.dto.participant.ParticipantRoleChangedEvent;
import org.example.chatservice.dto.participant.ParticipantsAddedEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ParticipantEventListener {
    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onParticipantsAdded(ParticipantsAddedEvent event) {
        messagingTemplate.convertAndSend(
                "/topic/conversation." + event.conversationId() + ".participants",
                Map.of(
                        "action", "added",
                        "addedBy", event.addedByUserId(),
                        "userIds", event.participantUserIds()
                )
        );

        log.info("participant added successfully in conversation {}", event.conversationId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onParticipantRemoved(ParticipantRemovedEvent event) {
        messagingTemplate.convertAndSend(
                "/topic/conversation." + event.conversationId() + ".participants",
                Map.of(
                        "action", "removed",
                        "userId", event.userId()
                )
        );

        log.info("participant removed successfully {}", event.userId());

        messagingTemplate.convertAndSendToUser(
                event.userId().toString(),
                "/queue/notifications",
                Map.of(
                        "type", "REMOVED_FROM_CONVERSATION",
                        "conversationId", event.conversationId()
                )
        );

        log.info("participant removed successfully {}", event.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleRoleChanged(ParticipantRoleChangedEvent event) {
        messagingTemplate.convertAndSend(
                "/topic/conversation." + event.conversationId() + ".participants",
                Map.of(
                        "action", "role_changed",
                        "userId", event.targetUserId(),
                        "oldRole", event.oldRole().name(),
                        "newRole", event.newRole().name(),
                        "changedBy", event.actorId()
                )
        );

        log.info("participant role {} changed successfully {}", event.newRole().name(), event.oldRole().name());
    }
}