package org.example.tutorservice.repository;

import org.example.tutorservice.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {
    Optional<Attachment> findByStorageKey(String storageKey);

    Optional<Attachment> findByCredentialId(UUID credentialId);

    @Modifying
    @Query("delete from Attachment a where a.deleted = true and a.deletedAt <= :thresholdDate")
    void deleteOlderThan(@Param("thresholdDate") Instant thresholdDate);
}
