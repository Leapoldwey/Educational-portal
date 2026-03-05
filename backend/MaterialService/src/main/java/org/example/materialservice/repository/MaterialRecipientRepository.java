package org.example.materialservice.repository;

import org.example.materialservice.entity.MaterialRecipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialRecipientRepository extends JpaRepository<MaterialRecipient, UUID> {
    boolean existsByMaterialIdAndRecipientId(UUID materialId, UUID recipientId);

    @Query("select mr.id from MaterialRecipient mr where mr.material.id = :materialId and mr.assignedByTutorId = :tutorId")
    Page<UUID> findIds(UUID materialId, UUID tutorId, Pageable pageable);

    @Query("select distinct mr from MaterialRecipient mr left join mr.material where mr.id in :ids")
    List<MaterialRecipient> findAllByIdsInWithMaterial(List<UUID> ids);

    Optional<MaterialRecipient> findByMaterial_IdAndRecipientId(UUID materialId, UUID recipientId);
    
    List<MaterialRecipient> findAllByMaterial_IdAndRecipientIdIn(UUID materialId, Collection<UUID> recipientIds);

    List<MaterialRecipient> findAllByMaterialIdAndAssignedByTutorId(UUID materialId, UUID assignedByTutorId);
}
