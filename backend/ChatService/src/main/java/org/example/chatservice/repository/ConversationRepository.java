package org.example.chatservice.repository;

import org.example.chatservice.entity.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    Optional<Conversation> findByDirectKey(String directKey);

    @Query("select cp.conversation.id from ConversationParticipant cp " +
            "where cp.userId = :userId " +
            "and cp.deletedForUser = false " +
            "order by cp.conversation.updatedAt desc")
    Page<UUID> findIdsByParticipantUserId(@Param("userId") UUID userId, Pageable pageable);


    @Query("select cp.conversation from ConversationParticipant cp " +
            "where cp.conversation.id in :ids " +
            "and cp.deletedForUser = false")
    List<Conversation> findAllByIdIn(@Param("ids") List<UUID> ids);

//    @Query(value = "select c.id " +
//            "from conversation_participant cp " +
//            "join conversation c on c.id = cp.conversation_id " +
//            "where cp.deleted_for_user = false " +
//            "and cp.user_id = :userId " +
//            "and c.title ilike '%' || :title || '%' " +
//            "order by similarity(c.title, :title) desc, c.updated_at desc",
//            countQuery =
//                    "select count(*) " +
//                            "from conversation_participant cp " +
//                            "join conversation c on c.id = cp.conversation_id " +
//                            "where cp.deleted_for_user = false " +
//                            "  and cp.user_id = :userId " +
//                            "  and c.title ilike '%' || :title || '%'",
//            nativeQuery = true)
//    Page<UUID> findIdsByTitleAndUserId(@Param("userId") UUID userId, @Param("title") String title, Pageable pageable);

    @Query(
            value = """
      SELECT c.id
      FROM conversation_participant cp_self
      JOIN conversation c ON c.id = cp_self.conversation_id
      LEFT JOIN conversation_participant cp_other ON cp_other.conversation_id = c.id
      WHERE cp_self.user_id = :userId
        AND cp_self.deleted_for_user = false
        AND (
              c.title ILIKE '%' || :title || '%'
              OR cp_other.display_name ILIKE '%' || :title || '%'
            )
      GROUP BY c.id, c.updated_at, c.title
      ORDER BY GREATEST(
                 COALESCE(MAX(similarity(cp_other.display_name, :title)), 0),
                 COALESCE(similarity(c.title, :title), 0)
               ) DESC,
               c.updated_at DESC
    """,
            countQuery = """
      SELECT COUNT(DISTINCT c.id)
      FROM conversation_participant cp_self
      JOIN conversation c ON c.id = cp_self.conversation_id
      LEFT JOIN conversation_participant cp_other ON cp_other.conversation_id = c.id
      WHERE cp_self.user_id = :userId
        AND cp_self.deleted_for_user = false
        AND (
              c.title ILIKE '%' || :title || '%'
              OR cp_other.display_name ILIKE '%' || :title || '%'
            )
    """,
            nativeQuery = true
    )
    Page<UUID> findIdsByTitleAndUserId(@Param("userId") UUID userId,
                                       @Param("title") String title,
                                       Pageable pageable);

    @Query("select c from Conversation c where c.id in :ids")
    List<Conversation> findAllByIdsIn(@Param("ids") List<UUID> ids);
}

