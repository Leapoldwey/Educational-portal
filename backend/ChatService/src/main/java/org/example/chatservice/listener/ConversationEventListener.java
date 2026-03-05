package org.example.chatservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.dto.conversation.ConversationDeletedForAllEvent;
import org.example.chatservice.dto.conversation.ConversationRenamedEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationEventListener {
    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRenamed(ConversationRenamedEvent event) {
        messagingTemplate.convertAndSend("/topic/conversation." + event.conversationId() + ".meta",
                Map.of("action", "renamed",
                        "title", event.newTitle(),
                        "by", event.changedBy()
                )
        );

        log.info("conversation with id {} renamed successfully", event.conversationId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onConversationDeleted(ConversationDeletedForAllEvent event) {
        messagingTemplate.convertAndSend("/topic/conversation." + event.conversationId() + ".deleted",
                Map.of("conversationId", event.conversationId(),
                        "deletedBy", event.actorId()
                )
        );

        log.info("conversation with id {} deleted successfully", event.conversationId());
    }
}
