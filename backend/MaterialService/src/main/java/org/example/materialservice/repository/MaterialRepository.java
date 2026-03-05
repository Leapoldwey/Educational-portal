package org.example.materialservice.repository;

import org.example.materialservice.entity.Material;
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

public interface MaterialRepository extends JpaRepository<Material, UUID> {
    boolean existsByS3Key(String s3Key);
    
    Optional<Material> findByS3Key(String s3Key);

    @Query("select m from Material m where m.tutorId = :tutorId and m.deleted = false order by m.createdAt desc")
    Page<Material> findAllByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select m.id from Material m where m.tutorId = :tutorId and m.deleted = false order by m.createdAt desc")
    Page<UUID> findIdsByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select mr.material.id " +
            "from MaterialRecipient mr " +
            "where mr.recipientId = :recipientId " +
            "and mr.material.deleted = false " +
            "order by mr.material.createdAt desc"
    )
    Page<UUID> findIdsByStudentId(@Param("recipientId") UUID recipientId, Pageable pageable);

    @Query("select distinct m from Material m where m.id in :ids and m.deleted = false")
    List<Material> findAllByIdIn(@Param("ids") List<UUID> ids);

    @Query("select m from Material m join MaterialRecipient mr " +
            "where mr.material.id = m.id " +
            "and m.tutorId = :tutorId " +
            "and mr.recipientId = :studentId " +
            "and m.deleted = false"
    )
    List<Material> findAllByTutorIdForStudent(@Param("tutorId") UUID tutorId,
                                              @Param("studentId") UUID studentId);

    @Query("select m from Material m join MaterialRecipient mr on mr.material.id = m.id " +
            "where mr.material.id = m.id " +
            "and mr.recipientId = :recipientId " +
            "and m.deleted = false"
    )
    List<Material> findAllByRecipientId(@Param("recipientId") UUID recipientId);

    @Modifying
    @Query("delete from Material m where m.deleted = true and m.deletedAt <= :thresholdDate")
    void deleteOlderThan(@Param("thresholdDate") Instant thresholdDate);
}

