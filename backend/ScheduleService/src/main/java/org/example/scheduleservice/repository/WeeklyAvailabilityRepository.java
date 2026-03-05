package org.example.scheduleservice.repository;

import org.example.scheduleservice.entity.WeeklyAvailability;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WeeklyAvailabilityRepository extends JpaRepository<WeeklyAvailability, UUID> {
    @Query("select wa.id from WeeklyAvailability wa where wa.tutorId = :tutorId")
    Page<UUID> findIdsByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select distinct wa from WeeklyAvailability wa left join fetch wa.timeSlots ts where wa.id in :ids " +
            "order by ts.dayOfWeek asc, ts.startTime asc")
    List<WeeklyAvailability> findAllByIdsInWithTimeSlot(@Param("ids") List<UUID> ids);

    Optional<WeeklyAvailability> findByTutorId(UUID tutorId);

    List<WeeklyAvailability> findAllByTutorId(UUID tutorId);
}
