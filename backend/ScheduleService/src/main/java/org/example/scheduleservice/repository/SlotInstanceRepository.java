package org.example.scheduleservice.repository;

import org.example.scheduleservice.entity.SlotInstance;
import org.example.scheduleservice.enums.SlotInstanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SlotInstanceRepository extends JpaRepository<SlotInstance, UUID> {
    @Modifying
    @Query("update SlotInstance s set s.status = :newStatus where s.id in :ids")
    int updateStatusBatch(@Param("ids") List<UUID> ids, @Param("newStatus") SlotInstanceStatus newStatus);

    Optional<SlotInstance> findById(UUID id);

    @Query("select si from SlotInstance si " +
            "where si.tutorId = :tutorId " +
            "and si.date between :from and :to and si.status = 'AVAILABLE'" +
            "order by si.startTime")
    Page<SlotInstance> findAvailableByTutorAndDateRange(@Param("tutorId") UUID tutorId,
                                                        @Param("from") LocalDate from,
                                                        @Param("to") LocalDate to,
                                                        Pageable pageable);

    @Modifying
    @Query("update SlotInstance s set s.bookingId = :bookingId, s.status = 'BOOKED' " +
            "where s.id = :id and s.bookingId is null")
    int claimSlotInstance(@Param("id") UUID id, @Param("bookingId") UUID bookingId);

    @Modifying
    @Query("update SlotInstance s set s.bookingId = null, s.status = 'AVAILABLE' " +
            "where s.id = :id and s.bookingId = :bookingId")
    int releaseSlotInstance(@Param("id") UUID id, @Param("bookingId") UUID bookingId);

    @Modifying
    @Query("delete from SlotInstance s " +
            "where s.availabilitySlotId = :availabilitySlotId " +
            "and s.date >= :fromDate " +
            "and s.status = 'AVAILABLE'")
    void deleteByAvailabilitySlotIdAndDateGreaterOrEqualAndStatus(@Param("availabilitySlotId") UUID availabilitySlotId,
                                                                  @Param("fromDate") LocalDate fromDate);


    @Modifying
    @Query(value = """
        INSERT INTO slot_instance (id, availability_slot_id, tutor_id, date, start_time, end_time, status, version)
        VALUES (:id, :availabilityId, :tutorId, :date, :start, :end, :status, 0)
        ON CONFLICT (availability_slot_id, date) DO NOTHING
        """, nativeQuery = true)
    int insertIfNotExistsNative(@Param("id") UUID id,
                                @Param("availabilityId") UUID availabilityId,
                                @Param("tutorId") UUID tutorId,
                                @Param("date") LocalDate date,
                                @Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end,
                                @Param("status") String status);
}
