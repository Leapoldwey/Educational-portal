package org.example.scheduleservice.repository;

import org.example.scheduleservice.entity.Booking;
import org.example.scheduleservice.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    @Query("select b from Booking b where b.tutorId = :tutorId")
    Page<Booking> findAllByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select b from Booking b where b.studentId = :studentId")
    Page<Booking> findAllByStudentId(@Param("studentId") UUID studentId, Pageable pageable);

    Page<Booking> findAllByStatusAndEndTimeBefore(BookingStatus status, LocalDateTime endBefore, Pageable pageable);

    @Modifying
    @Query("update Booking b set b.status = :newStatus where b.id in :ids")
    int updateStatusBatch(@Param("ids") List<UUID> ids, @Param("newStatus") BookingStatus newStatus);


    @Query("select count(b) > 0 from Booking b where b.tutorId = :tutorId and b.startTime < :end and b.endTime > :start " +
            "and b.status in ('COMPLETED', 'CONFIRMED')")
    boolean existsOverlapping(@Param("tutorId") UUID tutorId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end);

    @Query("select count(b) > 0 from Booking b where b.tutorId = :tutorId and " +
            "b.id <> :bookingId and b.startTime < :end and b.endTime > :start")
    boolean existsOverlappingExcludingSelf(UUID tutorId,
                                           UUID bookingId,
                                           LocalDateTime start,
                                           LocalDateTime end);

    @Query("select b from Booking b where b.tutorId = :tutorId and b.status = 'CONFIRMED'")
    Page<Booking> findAllConfirmedByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select b from Booking b where b.studentId = :studentId and b.status = 'CONFIRMED'")
    Page<Booking> findAllConfirmedByStudentId(@Param("studentId") UUID studentId, Pageable pageable);

    @Query("select b from Booking b where b.tutorId = :tutorId and b.status = 'COMPLETED'")
    Page<Booking> findAllCompletedByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select b from Booking b where b.studentId = :studentId and b.status = 'COMPLETED'")
    Page<Booking> findAllCompletedByStudentId(@Param("studentId") UUID studentId, Pageable pageable);

    @Query("select b from Booking b where b.tutorId = :tutorId and b.status = 'CANCELLED' or b.status = 'REJECTED'")
    Page<Booking> findAllCancelledByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select b from Booking b where b.studentId = :studentId and b.status = 'CANCELLED' or b.status = 'REJECTED'")
    Page<Booking> findAllCancelledByStudentId(@Param("studentId") UUID studentId, Pageable pageable);
}
