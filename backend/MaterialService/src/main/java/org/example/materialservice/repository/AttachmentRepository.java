package org.example.materialservice.repository;

import org.example.materialservice.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {
    Optional<Attachment> findByStorageKey(String storageKey);

    Optional<Attachment> findByMaterialId(UUID materialId);

    @Modifying
    @Query("delete from Attachment a where a.deleted = true and a.deletedAt <= :thresholdDate")
    void deleteOlderThan(@Param("thresholdDate") Instant thresholdDate);

    @Modifying
    @Query("delete from Attachment a " +
            "where a.status in ('UPLOADING', 'VERIFIED', 'REJECTED') " +
            "and a.deletedAt <= :thresholdDate")
    void deleteUnusedOlderThan(@Param("thresholdDate") Instant thresholdDate);
}
