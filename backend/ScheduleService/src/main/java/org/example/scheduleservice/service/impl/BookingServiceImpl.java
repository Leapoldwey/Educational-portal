package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.scheduleservice.aop.Auditable;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.booking.*;
import org.example.scheduleservice.entity.Booking;
import org.example.scheduleservice.entity.SlotInstance;
import org.example.scheduleservice.enums.ActorType;
import org.example.scheduleservice.enums.BookingStatus;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.mapper.BookingMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.BookingRepository;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.example.scheduleservice.service.BookingService;
import org.example.scheduleservice.service.OutboxPublisher;
import org.example.scheduleservice.service.SlotInstanceService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private final DynamicCounters counters;
    private final BookingMapper bookingMapper;
    private final OutboxPublisher outboxPublisher;
    private final ProfileResolver profileResolver;
    private final BookingRepository bookingRepository;
    private final SlotInstanceService slotInstanceService;
    private final ApplicationEventPublisher eventPublisher;
    private final SlotInstanceRepository slotInstanceRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_BOOKING", entityType = "Booking")
    public CreatedBooking create(UUID userId, ActorType actorType, CreatingBooking dto) {
        Map<ActorType, UUID> uuids = assigningIds(userId, actorType, dto.counterpartyId());
        UUID tutorId = uuids.get(ActorType.TUTOR);
        UUID studentId = uuids.get(ActorType.STUDENT);

        validateTime(dto.startTime(), dto.endTime());

        isOverlapping(tutorId, dto.startTime(), dto.endTime());

        bookingYourself(studentId, tutorId);

        Booking booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setStudentId(studentId);
        booking.setTutorId(tutorId);
        booking.setStartTime(dto.startTime());
        booking.setEndTime(dto.endTime());
        booking.setSlotInstanceId(null);
        booking.setStatus(BookingStatus.PENDING);

        bookingRepository.save(booking);

        outboxPublisher.createBookingEvent(
                booking.getId(),
                booking.getStudentId(),
                booking.getTutorId(),
                booking.getStartTime()
        );

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "created")
        ).increment();

        return bookingMapper.toCreatedDto(booking);
    }

    @Override
    @Transactional
    @Auditable(action = "CREATED_BOOKING_FROM_SLIT", entityType = "Booking")
    public CreatedBooking createFromSlot(UUID userId, UUID slotInstanceId) {
        UUID studentId = profileResolver.getStudentByUser(userId)
                .map(StudentDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND, userId));

        SlotInstance instance = slotInstanceRepository.findById(slotInstanceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SLOT_INSTANCE_NOT_FOUND, slotInstanceId));

        validateTime(instance.getStartTime(), instance.getEndTime());

        isOverlapping(instance.getTutorId(), instance.getStartTime(), instance.getEndTime());

        UUID bookingId = UUID.randomUUID();
        boolean claimed = slotInstanceService.claimSlotInstance(instance.getId(), bookingId);

        if (!claimed) {
            throw new BusinessException(ErrorCode.TIME_ALREADY_BOOKED);
        }

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setTutorId(instance.getTutorId());
        booking.setStudentId(studentId);
        booking.setStartTime(instance.getStartTime());
        booking.setEndTime(instance.getEndTime());
        booking.setSlotInstanceId(instance.getId());
        booking.setStatus(BookingStatus.PENDING);
        booking.setFromTutorSchedule(true);
        bookingRepository.save(booking);

        outboxPublisher.createBookingEvent(
                booking.getId(),
                booking.getStudentId(),
                booking.getTutorId(),
                booking.getStartTime()
        );

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "created-from-slot")
        ).increment();

        return bookingMapper.toCreatedDto(booking);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATED_BOOKING", entityType = "Booking")
    public UpdatedBooking update(UUID bookingId, UUID userId, ActorType actorType, UpdatingBooking dto) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        validateAccess(userId, actorType, booking);

        validateTime(dto.startTime(), dto.endTime());

        isOverlappingExcludingSelf(booking.getTutorId(), dto.startTime(), dto.endTime(), bookingId);

        bookingMapper.updatingFromDto(dto, booking);

        bookingRepository.save(booking);

        outboxPublisher.updateBookingEvent(
                bookingId,
                booking.getStudentId(),
                booking.getTutorId(),
                dto.startTime(),
                dto.endTime()
                );

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "updated")
        ).increment();

        return bookingMapper.toUpdatedDto(booking);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void attachMeetingLink(UUID bookingId, String joinUrl) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow();

        booking.setMeetingUrl(joinUrl);

        bookingRepository.save(booking);
    }

    @Override
    @Transactional
    @Auditable(action = "CONFIRMED_BOOKING", entityType = "Booking")
    public BookingDto confirm(UUID userId, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        validateTutorAccess(userId, booking);

        validateStatus(booking, BookingStatus.PENDING);

        isOverlappingExcludingSelf(booking.getTutorId(), booking.getStartTime(), booking.getEndTime(), bookingId);

        booking.setStatus(BookingStatus.CONFIRMED);

        bookingRepository.save(booking);

        outboxPublisher.confirmBookingEvent(
                bookingId,
                booking.getStudentId(),
                booking.getTutorId(),
                booking.getStartTime()
                );

        eventPublisher.publishEvent(new BookingConfirmedEvent(bookingId));

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "confirmed")
        ).increment();


        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional
    @Auditable(action = "REJECTED_BOOKING", entityType = "Booking")
    public BookingDto reject(UUID userId, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        validateTutorAccess(userId, booking);

        validateStatus(booking, BookingStatus.PENDING);

        if (!booking.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.CANNOT_CANCEL_PAST_BOOKING);
        }

        UUID slotInstanceId = booking.getSlotInstanceId();
        if (slotInstanceId != null) {
            int updated = slotInstanceRepository.releaseSlotInstance(slotInstanceId, bookingId);
            if (updated == 1) {
                counters.counter("schedule.service.slot-instance.processed_total",
                        Tags.of("entity","slot-instance","operation","released")).increment();
            } else {
                log.warn("failed to release slot instance {} for booking {}", slotInstanceId, bookingId);
            }
        }

        booking.setStatus(BookingStatus.REJECTED);

        bookingRepository.save(booking);

        outboxPublisher.rejectBookingEvent(
                bookingId,
                booking.getStudentId(),
                booking.getTutorId(),
                booking.getStartTime()
        );

        eventPublisher.publishEvent(new BookingCancelledEvent(bookingId));

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "rejected")
        ).increment();

        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional
    @Auditable(action = "CANCELED_BOOKING", entityType = "Booking")
    public BookingDto cancel(UUID userId, ActorType actorType, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        validateAccess(userId, actorType, booking);

        if (booking.getStatus() == BookingStatus.REJECTED ||
                booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.INVALID_BOOKING_STATE);
        }

        if (!booking.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.CANNOT_CANCEL_PAST_BOOKING);
        }

        UUID slotInstanceId = booking.getSlotInstanceId();
        if (slotInstanceId != null) {
            int updated = slotInstanceRepository.releaseSlotInstance(slotInstanceId, bookingId);
            if (updated == 1) {
                counters.counter("schedule.service.slot-instance.processed_total",
                        Tags.of("entity","slot-instance","operation","released")).increment();
            } else {
                log.warn("failed to release slot instance {} for booking {}", slotInstanceId, bookingId);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);

        bookingRepository.save(booking);

        outboxPublisher.cancelBookingEvent(
                bookingId,
                booking.getStudentId(),
                booking.getTutorId(),
                booking.getStartTime()
        );

        eventPublisher.publishEvent(new BookingCancelledEvent(bookingId));

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "cancelled")
        ).increment();

        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingDto findById(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingDto> findAllByTutorId(UUID tutorId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllByTutorId(tutorId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingDto> findAllByStudentId(UUID studentId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllByStudentId(studentId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllConfirmedByTutorId(UUID tutorId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllConfirmedByTutorId(tutorId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllConfirmedByStudentId(UUID studentId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllConfirmedByStudentId(studentId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllCompletedByTutorId(UUID tutorId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllCompletedByTutorId(tutorId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllCompletedByStudentId(UUID studentId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllCompletedByStudentId(studentId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllCancelledByTutorId(UUID tutorId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllCancelledByTutorId(tutorId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    public Page<BookingDto> findAllCancelledByStudentId(UUID studentId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findAllCancelledByStudentId(studentId, pageable);

        return bookings.map(bookingMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_BOOKING", entityType = "Booking")
    public void deleteById(UUID bookingId, UUID userId, ActorType actorType) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND, bookingId));

        validateAccess(userId, actorType, booking);

        bookingRepository.delete(booking);

        counters.counter(
                "schedule.service.booking.processed_total",
                Tags.of("entity", "booking",
                        "operation", "deleted")
        ).increment();
    }


    private void validateAccess(UUID userId, ActorType actorType, Booking booking) {
        if (actorType == ActorType.STUDENT) {
            UUID studentId = profileResolver.getStudentByUser(userId)
                    .map(StudentDto::id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

            if (!booking.getStudentId().equals(studentId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
            return;
        }

        if (actorType == ActorType.TUTOR) {
            UUID tutorId = profileResolver.getTutorByUser(userId)
                    .map(TutorDto::id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

            if (!booking.getTutorId().equals(tutorId)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
            return;
        }

        throw new BusinessException(ErrorCode.ACCESS_DENIED);
    }

    private void validateTutorAccess(UUID userId, Booking booking) {
        UUID tutorId = profileResolver.getTutorByUser(userId)
                .map(TutorDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND));

        if (!booking.getTutorId().equals(tutorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }

    private Map<ActorType, UUID> assigningIds(UUID userId, ActorType actorType, UUID counterpartyId) {
        UUID studentId;
        UUID tutorId;

        if (actorType == ActorType.STUDENT) {
            studentId = profileResolver.getStudentByUser(userId)
                    .map(StudentDto::id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND, userId));
            tutorId = counterpartyId;
        } else {
            tutorId = profileResolver.getTutorByUser(userId)
                    .map(TutorDto::id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TUTOR_NOT_FOUND, actorType));
            studentId = counterpartyId;
        }

        return Map.of(ActorType.STUDENT, studentId, ActorType.TUTOR, tutorId);
    }

    private void validateTime(LocalDateTime startTime, LocalDateTime endTime) {
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.INVALID_SLOT);
        }
    }

    private void isOverlapping(UUID tutorId, LocalDateTime start, LocalDateTime end) {
        if (bookingRepository.existsOverlapping(tutorId, start, end)) {
            throw new BusinessException(ErrorCode.TIME_ALREADY_BOOKED);
        }
    }

    private void isOverlappingExcludingSelf(UUID tutorId,
                                            LocalDateTime startTime,
                                            LocalDateTime endTime,
                                            UUID bookingId) {
        if (bookingRepository.existsOverlappingExcludingSelf(tutorId, bookingId, startTime, endTime)) {
            throw new BusinessException(ErrorCode.TIME_ALREADY_BOOKED);
        }
    }

    private void bookingYourself(UUID studentId, UUID tutorId) {
        if (studentId.equals(tutorId)) {
            throw new BusinessException(ErrorCode.INVALID_COUNTERPARTY);
        }
    }

    private void validateStatus(Booking booking, BookingStatus expected) {
        if (booking.getStatus() != expected) {
            throw new BusinessException(
                    ErrorCode.INVALID_BOOKING_STATE,
                    booking.getStatus()
            );
        }
    }
}
