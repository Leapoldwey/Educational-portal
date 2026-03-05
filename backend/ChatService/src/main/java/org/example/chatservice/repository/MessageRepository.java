package org.example.chatservice.repository;

import org.example.chatservice.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    @Query(value = "select m.id " +
            "from Message m " +
            "where m.conversation_id = :conversationId " +
            "and m.deleted = false " +
            "and m.content ilike '%' || :text || '%' " +
            "order by similarity(m.content, :text) desc, m.created_at desc",
            countQuery =
                    "select count(*) " +
                            "from message m " +
                            "where m.conversation_id = :conversationId " +
                            "and m.deleted = false " +
                            "and m.content ilike '%' || :text || '%' ",
            nativeQuery = true)
    Page<UUID> findIds(@Param("userId") UUID userId, @Param("conversationId") UUID conversationId,
                       @Param("text") String text, Pageable pageable);

    @Query("select m from Message m join fetch m.conversation c where m.id in :ids")
    List<Message> findAllByIdsIn(@Param("ids") List<UUID> ids);

    @Query("select m from Message m " +
            "where m.conversation.id = :conversationId " +
            "and m.createdAt < :before " +
            "and m.deleted = false " +
            "order by m.createdAt desc")
    List<Message> findBeforeByConversation(@Param("conversationId") UUID conversationId,
                                           @Param("before") Instant before,
                                           Pageable pageable);

//    @Query("select m from Message m " +
//            "where m.id in (" +
//            "   select max(m2.id) from Message m2 " +
//            "   where m2.conversation.id in :conversationIds " +
//            "   group by m2.conversation.id" +
//            ")")
    @Query(value = "SELECT DISTINCT ON (m.conversation_id) m.* FROM message m " +
                    "WHERE m.conversation_id IN (:conversationIds) " +
                    "ORDER BY m.conversation_id, m.created_at DESC, m.id DESC", nativeQuery = true)
    List<Message> findLastMessagesByConversationIds(@Param("conversationIds") List<UUID> conversationIds);

    @Query("select m.id from Message m " +
            "where m.conversation.id = :conversationId " +
            "and m.deleted = false " +
            "order by m.createdAt desc")
    Page<UUID> findLatestIdsByConversation(@Param("conversationId") UUID conversationId,
                                           Pageable pageable);

    @Query("select m.id from Message m " +
            "where m.conversation.id = :conversationId " +
            "and m.createdAt < :before " +
            "and m.deleted = false " +
            "order by m.createdAt desc")
    Page<UUID> findBeforeIdsByConversation(@Param("conversationId") UUID conversationId,
                                           @Param("before") Instant before,
                                           Pageable pageable);

    // Метод для загрузки сообщений с отправителями
    @Query("select distinct m from Message m " +
            "left join fetch m.conversation " +
            "where m.id in :ids " +
            "order by m.createdAt desc")
    List<Message> findAllByIdInWithConversation(@Param("ids") List<UUID> ids);

    List<Message> findVisibleAllByConversationId(UUID conversationId);

    @Query("select m from Message m " +
            "where m.conversation.id = :convId " +
            "and m.deleted = false " +
            "order by m.createdAt desc")
    List<Message> findLatestByConversation(UUID convId, Pageable pageable);

    @Query("select m from Message m " +
            "where m.conversation.id = :conversationId and m.createdAt < :before and m.deleted = false " +
            "order by m.createdAt desc")
    List<Message> findByConversationIdBeforeAndNotDeleted(@Param("conversationId") UUID conversationId,
                                                          @Param("before") Instant before);

    Optional<Message> findTopByConversationIdOrderByCreatedAtDesc(UUID conversationId);

    @Query("select count(ms) from MessageStatus ms where ms.userId = :userId " +
            "and ms.status != 'READ' " +
            "and ms.message.conversation.id = :convId")
    long countUnreadByConversation(@Param("convId") UUID convId, @Param("userId") UUID userId);

    @Query("select m from Message m join fetch m.conversation where m.id = :messageId")
    Optional<Message> findByIdWithConversation(@Param("messageId") UUID messageId);

    @Modifying
    @Query("update Message m set m.deleted = true where m.conversation.id = :convId")
    int markMessagesDeletedByConversationId(UUID convId);
}
