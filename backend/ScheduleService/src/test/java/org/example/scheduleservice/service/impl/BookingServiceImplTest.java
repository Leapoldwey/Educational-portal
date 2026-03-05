package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.booking.*;
import org.example.scheduleservice.entity.Booking;
import org.example.scheduleservice.entity.SlotInstance;
import org.example.scheduleservice.enums.ActorType;
import org.example.scheduleservice.enums.BookingStatus;
import org.example.scheduleservice.enums.SlotInstanceStatus;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.mapper.BookingMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.BookingRepository;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.example.scheduleservice.service.OutboxPublisher;
import org.example.scheduleservice.service.SlotInstanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private BookingMapper bookingMapper;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private ProfileResolver profileResolver;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private SlotInstanceService slotInstanceService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private SlotInstanceRepository slotInstanceRepository;
    @Mock
    private Counter counter;

    @InjectMocks private BookingServiceImpl service;

    private UUID userId;
    private UUID tutorId;
    private UUID studentId;
    private UUID bookingId;
    private UUID slotInstanceId;
    private UUID availabilitySlotId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;


    @BeforeEach
    void initial() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        slotInstanceId = UUID.randomUUID();
        availabilitySlotId = UUID.randomUUID();
        startTime = LocalDateTime.now();
        endTime = LocalDateTime.now().plusHours(1);
    }

    @Test
    void create_studentActor_valid_createsBooking() {
        //given
        CreatingBooking dto = new CreatingBooking(
                startTime,
                endTime,
                tutorId
        );
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "nem", "url")));
        when(bookingMapper.toCreatedDto(any())).thenReturn(new CreatedBooking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                "PENDING"
        ));
        doAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            assertEquals(studentId, b.getStudentId());
            assertEquals(tutorId, b.getTutorId());
            return null;
        }).when(bookingRepository).save(any(Booking.class));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedBooking created = service.create(userId, ActorType.STUDENT, dto);

        //then
        assertNotNull(created);
        verify(outboxPublisher).createBookingEvent(any(), eq(studentId), eq(tutorId), any());
    }

    @Test
    void createFromSlot_claimFails_throws() {
        //given
        when(profileResolver.getStudentByUser(userId)).thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));
        when(slotInstanceRepository.findById(slotInstanceId))
                .thenReturn(Optional.of(new SlotInstance(
                        slotInstanceId,
                        availabilitySlotId,
                        tutorId,
                        LocalDate.now(),
                        startTime,
                        endTime,
                        SlotInstanceStatus.AVAILABLE,
                        bookingId,
                        1L)));
        when(slotInstanceService.claimSlotInstance(any(), any())).thenReturn(false);

        //when then
        assertThrows(BusinessException.class, () -> service.createFromSlot(userId, slotInstanceId));
    }

    @Test
    void confirm_success_changesStatusPublishesEvent() {
        //given
        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setTutorId(tutorId);
        booking.setStudentId(studentId);
        booking.setStatus(BookingStatus.PENDING);
        booking.setStartTime(LocalDateTime.now().plusDays(1));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(tutorId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(bookingMapper.toDto(booking))
                .thenReturn(new BookingDto(
                        bookingId,
                        tutorId,
                        studentId,
                        "url",
                        startTime,
                        endTime,
                        BookingStatus.CONFIRMED));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        BookingDto dto = service.confirm(tutorId, bookingId);

        //then
        assertNotNull(dto);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        verify(outboxPublisher).confirmBookingEvent(eq(bookingId), eq(studentId), eq(tutorId), any());
        verify(eventPublisher).publishEvent(any(BookingConfirmedEvent.class));
    }
    @Test
    void reject_releasesSlotInstance_whenPresent() {
        //given
        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setTutorId(tutorId);
        booking.setStudentId(studentId);
        booking.setStatus(BookingStatus.PENDING);
        booking.setStartTime(LocalDateTime.now().plusDays(1));
        booking.setSlotInstanceId(slotInstanceId);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(tutorId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(slotInstanceRepository.releaseSlotInstance(slotInstanceId, bookingId)).thenReturn(1);
        when(bookingMapper.toDto(booking))
                .thenReturn(new BookingDto(
                        bookingId,
                        tutorId,
                        studentId,
                        "url",
                        startTime,
                        endTime,
                        BookingStatus.REJECTED));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        BookingDto dto = service.reject(tutorId, bookingId);

        //then
        assertNotNull(dto);
        assertEquals(BookingStatus.REJECTED, booking.getStatus());
        verify(slotInstanceRepository).releaseSlotInstance(slotInstanceId, bookingId);
        verify(eventPublisher).publishEvent(any(BookingCancelledEvent.class));
    }

    @Test
    void attachMeetingLink_ok() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        //when
        service.attachMeetingLink(bookingId, "new-url");

        //then
        assertEquals("new-url", booking.getMeetingUrl());
        ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(bookingCaptor.capture());
        Booking savedBooking = bookingCaptor.getValue();
        assertEquals(bookingId, savedBooking.getId());
        assertEquals("new-url", savedBooking.getMeetingUrl());
    }

    @Test
    void confirm_confirmed() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(bookingMapper.toDto(any())).thenReturn(new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                startTime,
                endTime,
                BookingStatus.CONFIRMED
        ));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.confirm(userId, bookingId);

        //then
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        verify(outboxPublisher).confirmBookingEvent(eq(bookingId), any(), any(), any());
        verify(eventPublisher).publishEvent(any(BookingConfirmedEvent.class));
        verify(bookingRepository).save(booking);
    }

    @Test
    void confirm_wrongTutor_throw() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(UUID.randomUUID(), "name", "url")));

        assertThrows(BusinessException.class,
                () -> service.confirm(userId, bookingId));
    }

    @Test
    void reject_rejected() {
        //given
        LocalDateTime futureStartTime = LocalDateTime.now().plusDays(1);
        LocalDateTime futureEndTime = futureStartTime.plusHours(1);
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                futureStartTime,
                futureEndTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(bookingMapper.toDto(any())).thenReturn(new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                futureStartTime,
                futureEndTime,
                BookingStatus.REJECTED
        ));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.reject(userId, bookingId);

        //then
        assertEquals(BookingStatus.REJECTED, booking.getStatus());
        verify(outboxPublisher).rejectBookingEvent(eq(bookingId), any(), any(), any());
    }

    @Test
    void reject_pastBooking_throw() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        booking.setStartTime(LocalDateTime.now().minusHours(1));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));

        //when /then
        assertThrows(BusinessException.class,
                () -> service.reject(userId, bookingId));
    }

    @Test
    void cancel_cancelled() {
        //given
        LocalDateTime futureStartTime = LocalDateTime.now().plusDays(1);
        LocalDateTime futureEndTime = futureStartTime.plusHours(1);
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                futureStartTime,
                futureEndTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));
        when(bookingMapper.toDto(any())).thenReturn(new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                startTime,
                endTime,
                BookingStatus.CANCELLED
        ));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.cancel(userId, ActorType.STUDENT, bookingId);

        //then
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(outboxPublisher).cancelBookingEvent(eq(bookingId), any(), any(), any());
    }

    @Test
    void cancel_invalidState_throw() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        booking.setStatus(BookingStatus.REJECTED);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));

        //when / then
        assertThrows(BusinessException.class,
                () -> service.cancel(userId, ActorType.STUDENT, bookingId));
    }

    @Test
    void findById_notFound_throw() {
        //given
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.findById(bookingId));
    }

    @Test
    void delete_deleted() {
        //given
        LocalDateTime futureStartTime = LocalDateTime.now().plusDays(1);
        LocalDateTime futureEndTime = futureStartTime.plusHours(1);
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                futureStartTime,
                futureEndTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(studentId, "name", "url")));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.deleteById(bookingId, userId, ActorType.STUDENT);

        //then
        verify(bookingRepository).delete(booking);
    }

    @Test
    void delete_noAccess_throw() {
        //given
        Booking booking = new Booking(
                bookingId,
                tutorId,
                studentId,
                startTime,
                endTime,
                slotInstanceId,
                "url",
                BookingStatus.PENDING,
                true
        );
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(UUID.randomUUID(), "name", "url")));

        //when / then
        assertThrows(BusinessException.class,
                () -> service.deleteById(bookingId, userId, ActorType.STUDENT));
    }
}