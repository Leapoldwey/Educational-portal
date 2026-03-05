package org.example.scheduleservice.service;

import org.example.scheduleservice.dto.booking.*;
import org.example.scheduleservice.enums.ActorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface BookingService {
    CreatedBooking create(UUID userId, ActorType actorType, CreatingBooking dto);

    CreatedBooking createFromSlot(UUID userId, UUID availabilitySlotId);

    UpdatedBooking update(UUID bookingId, UUID userId, ActorType actorType, UpdatingBooking dto);

    void attachMeetingLink(UUID bookingId, String joinUrl);

    BookingDto confirm(UUID userId, UUID bookingId);

    BookingDto reject(UUID userId, UUID bookingId);

    BookingDto cancel(UUID userId, ActorType actorType, UUID bookingId);

    BookingDto findById(UUID bookingId);

    Page<BookingDto> findAllByTutorId(UUID tutorId, Pageable pageable);

    Page<BookingDto> findAllByStudentId(UUID studentId, Pageable pageable);

    Page<BookingDto> findAllConfirmedByTutorId(UUID tutorId, Pageable pageable);

    Page<BookingDto> findAllConfirmedByStudentId(UUID studentId, Pageable pageable);

    Page<BookingDto> findAllCompletedByTutorId(UUID tutorId, Pageable pageable);

    Page<BookingDto> findAllCompletedByStudentId(UUID studentId, Pageable pageable);

    Page<BookingDto> findAllCancelledByTutorId(UUID tutorId, Pageable pageable);

    Page<BookingDto> findAllCancelledByStudentId(UUID studentId, Pageable pageable);

    void deleteById(UUID bookingId, UUID userId, ActorType actorType);
}
