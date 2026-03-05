package org.example.chatservice.repository;

import org.example.chatservice.entity.ConversationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, UUID> {
    boolean existsByConversationIdAndUserId(UUID convId, UUID userId);

    boolean existsByConversationIdAndUserIdAndDeletedForUserFalse(UUID convId, UUID userId);

    List<ConversationParticipant> findByConversationId(UUID conversationId);

    @Query("select cp.userId from ConversationParticipant cp " +
            "where cp.conversation.id = :convId " +
            "and cp.deletedForUser = false")
    List<UUID> findUserIdsByConversationId(@Param("convId") UUID convId);

    @Query("select cp from ConversationParticipant cp join fetch cp.conversation c " +
            "where c.id = :convId and cp.userId = :userId")
    Optional<ConversationParticipant> findByConversationIdAndUserId(@Param("convId") UUID convId,
                                                                    @Param("userId") UUID userId);

    @Query("select cp from ConversationParticipant cp " +
            "where cp.conversation.id = :convId " +
            "and cp.userId = :userId " +
            "and cp.deletedForUser = false")
    Optional<ConversationParticipant> findActiveByConversationIdAndUserId(@Param("convId") UUID convId, @Param("userId") UUID userId);


    @Query("select count(cp) > 0 from ConversationParticipant cp " +
            "where cp.conversation.id = :conversationId " +
            "and cp.userId = :userId " +
            "and cp.role = 'ADMIN' " +
            "and cp.deletedForUser = false")
    boolean isAdmin(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);

    @Query("select count(cp) from ConversationParticipant cp " +
            "where cp.conversation.id = :conversationId " +
            "and cp.role = 'ADMIN' " +
            "and cp.deletedForUser = false")
    long countAdmins(@Param("conversationId") UUID conversationId);

    @Modifying
    @Query("update ConversationParticipant cp set cp.deletedForUser = :deleted where cp.conversation.id = :convId")
    int setDeletedForAllParticipants(@Param("convId") UUID convId,
                                     @Param("deleted") boolean deleted);

    List<ConversationParticipant> findAllByIdIn(Collection<UUID> ids);

    @Query("select distinct cp " +
            "from ConversationParticipant cp " +
            "left join cp.conversation " +
            "where cp.conversation.id in :ids " +
            "and cp.deletedForUser = false")
    List<ConversationParticipant> findAllByConversationIdIn(@Param("ids") List<UUID> ids);
}
