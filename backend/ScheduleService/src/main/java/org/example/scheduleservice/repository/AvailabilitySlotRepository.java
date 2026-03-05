package org.example.scheduleservice.repository;

import org.example.scheduleservice.entity.AvailabilitySlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, UUID> {
    @Query("select avs from AvailabilitySlot avs where avs.tutorId = :tutorId")
    Page<AvailabilitySlot> findAllByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select avs from AvailabilitySlot avs where avs.tutorId = :tutorId and avs.active = true")
    List<AvailabilitySlot> findAllActiveByTutorId(@Param("tutorId") UUID tutorId);
    
    @Query("select count(a) > 0 from AvailabilitySlot a where a.tutorId = :tutorId " +
            "and a.dayOfWeek = :dayOfWeek " +
            "and a.startTime < :end and a.endTime > :start")
    boolean existsOverlapping(@Param("tutorId") UUID tutorId,
                              @Param("dayOfWeek") DayOfWeek dayOfWeek,
                              @Param("start") LocalTime start,
                              @Param("end") LocalTime end);

    @Query("select count(a) > 0 from AvailabilitySlot a where a.tutorId = :tutorId " +
            "and a.dayOfWeek = :dayOfWeek " +
            "and a.id <> :availabilityId and a.startTime < :end and a.endTime > :start")
    boolean existsOverlappingExcludingSelf(@Param("tutorId") UUID tutorId,
                                           @Param("dayOfWeek") DayOfWeek dayOfWeek,
                                           @Param("start") LocalTime start,
                                           @Param("end") LocalTime end,
                                           @Param("availabilityId") UUID availabilityId);

    @Query("select avs from AvailabilitySlot avs where avs.active = true")
    List<AvailabilitySlot> findAllActive();

    @Query("select count(b) from Booking b join SlotInstance si on b.slotInstanceId = si.id " +
            "where si.availabilitySlotId = :availabilitySlotId " +
            "and si.date >= :fromDate and b.status = 'CONFIRMED'")
    long countConfirmedBookingsForAvailability(@Param("availabilitySlotId") UUID availabilitySlotId,
                                               @Param("fromDate") LocalDate fromDate);
}
