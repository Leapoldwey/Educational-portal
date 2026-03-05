package org.example.tutorservice.repository;

import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.enums.ProfileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, UUID>, TutorProfileRepositoryCustom {
    boolean existsTutorProfileByUserId(UUID userId);

    @Query("select tp.id from TutorProfile tp where tp.status = 'ACTIVE'")
    Page<UUID> findActiveIds(Pageable pageable);

    @Query("select tp from TutorProfile tp where tp.id in :ids and tp.status = 'ACTIVE'")
    List<TutorProfile> findAllActiveByIdIn(@Param("ids") List<UUID> ids);

    @Query("select tp.id from TutorProfile tp where tp.status = :status")
    Page<UUID> findIdsByStatus(@Param("status") ProfileStatus status, Pageable pageable);

    @Query("select tp from TutorProfile tp where tp.id in :ids and tp.status = :status")
    List<TutorProfile> findAllWithStatusByIdIn(@Param("status") ProfileStatus status, @Param("ids") List<UUID> ids);

    @Modifying
    @Query("update TutorProfile tp set tp.status = 'ACTIVE' where tp.status = 'DRAFT' and tp.id is not null")
    void updateTutorProfileActivateAll();

    Optional<TutorProfile> findByUserId(UUID userId);

    @Modifying
    @Query("update TutorProfile tp set tp.views = tp.views + :views where tp.id = :tutorId")
    void incrementViews(@Param("tutorId") UUID tutorId, @Param("views") long views);

    String sql = "UPDATE tutors SET orders_count = orders_count + 1 WHERE id = ?";

    @Modifying
    @Query("update TutorProfile tp set tp.ordersCount = tp.ordersCount + 1 where tp.id = :tutorId")
    int updateTutorOrders(@Param("tutorId") UUID tutorId);
}

