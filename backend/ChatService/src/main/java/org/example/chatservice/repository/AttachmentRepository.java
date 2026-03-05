package org.example.chatservice.repository;

import org.example.chatservice.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {
    boolean existsByConversationIdAndUploaderId(UUID conversationId, UUID uploaderId);

    List<Attachment> findByIdIn(List<UUID> ids);

    @Modifying
    @Query("delete from Attachment a " +
            "where a.status in ('UPLOADING', 'REJECTED') " +
            "and a.createdAt <= :thresholdDate")
    void deleteUnusedOlderThan(@Param("thresholdDate") Instant thresholdDate);
}
