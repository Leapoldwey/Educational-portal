package org.example.chatservice.repository;

import org.example.chatservice.dto.message.UnreadCountDto;
import org.example.chatservice.entity.MessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageStatusRepository extends JpaRepository<MessageStatus, UUID> {
    @Query("select count(ms) from MessageStatus ms " +
            "where ms.message.conversation.id =:conversationId " +
            "and ms.userId =:userId " +
            "and ms.status<> 'READ'")
    long countUnread(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);

    @Modifying
    @Query("update MessageStatus ms set ms.status = 'READ', ms.statusAt = current_timestamp " +
            "where ms.userId = :userId " +
            "and ms.message.id in (select m.id from Message m where m.conversation.id = :convId " +
            "and m.createdAt <= :ts)")
    void markReadUpTo(@Param("convId") UUID convId, @Param("userId") UUID userId, @Param("ts") Instant ts);

    @Query("select new org.example.chatservice.dto.message.UnreadCountDto(" +
            "ms.message.conversation.id, " +
            "count(ms)) " +
            "from MessageStatus ms " +
            "where ms.message.conversation.id in :conversationIds " +
            "and ms.userId = :userId " +
            "and ms.status = 'UNREAD' " +
            "group by ms.message.conversation.id")
    List<UnreadCountDto> countUnreadByConversationIds(
            @Param("conversationIds") List<UUID> conversationIds,
            @Param("userId") UUID userId);
}
