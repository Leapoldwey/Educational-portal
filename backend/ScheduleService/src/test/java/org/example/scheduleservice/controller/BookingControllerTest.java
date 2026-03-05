package org.example.scheduleservice.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.scheduleservice.config.ActorContextResolver;
import org.example.scheduleservice.dto.booking.*;
import org.example.scheduleservice.enums.ActorType;
import org.example.scheduleservice.enums.BookingStatus;
import org.example.scheduleservice.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookingController.class)
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private ActorContextResolver actorContextResolver;

    private UUID userId;
    private UUID counterpartryId;
    private UUID bookingId;
    private UUID tutorId;
    private UUID studentId;
    private UUID slotInstanceId;

    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        counterpartryId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        slotInstanceId = UUID.randomUUID();
    }

    @Test
    void create_valid_created() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        CreatingBooking creating = new CreatingBooking(
                start,
                end,
                counterpartryId
        );
        CreatedBooking created = new CreatedBooking(
                bookingId,
                tutorId,
                studentId,
                start,
                end,
                "PENDING"
        );
        doNothing().when(actorContextResolver).validate(any(), any());
        when(bookingService.create(eq(userId), eq(ActorType.STUDENT), any(CreatingBooking.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/bookings")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .header("X-Actor-Type", ActorType.STUDENT.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.id().toString()));
        verify(bookingService, times(1)).create(eq(userId), eq(ActorType.STUDENT), any(CreatingBooking.class));
    }

    @Test
    void createFromSlot_ok() throws Exception {
        //given
        CreatingBookingFromSlotRequest req = new CreatingBookingFromSlotRequest(slotInstanceId);
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        CreatingBooking creating = new CreatingBooking(
                start,
                end,
                counterpartryId
        );
        CreatedBooking created = new CreatedBooking(
                bookingId,
                tutorId,
                studentId,
                start,
                end,
                "PENDING"
        );
        when(bookingService.createFromSlot(eq(userId), eq(slotInstanceId))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/bookings/fromSlot")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.id().toString()));

        verify(bookingService, times(1)).createFromSlot(eq(userId), eq(slotInstanceId));
    }

    @Test
    void update_ok() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        UpdatingBooking updatingBooking = new UpdatingBooking(
                start,
                end
        );
        UpdatedBooking updatedBooking = new UpdatedBooking(
                bookingId,
                tutorId,
                studentId,
                "url",
                start,
                end,
                "PENDING"
        );
        doNothing().when(actorContextResolver).validate(any(), any());
        when(bookingService.update(eq(bookingId), eq(userId), eq(ActorType.TUTOR), any(UpdatingBooking.class)))
                .thenReturn(updatedBooking);

        //when / then
        mockMvc.perform(put("/api/v1/bookings/{id}", bookingId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .header("X-Actor-Type", ActorType.TUTOR.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatingBooking)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId.toString()));

        verify(bookingService, times(1)).update(eq(bookingId), eq(userId), eq(ActorType.TUTOR), any(UpdatingBooking.class));
    }

    @Test
    void confirm_ok() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        BookingDto dto = new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                start,
                end,
                BookingStatus.CONFIRMED
        );
        when(bookingService.confirm(eq(userId), eq(bookingId))).thenReturn(dto);

        //when / then
        mockMvc.perform(post("/api/v1/bookings/confirm/{bookingId}", bookingId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId.toString()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        verify(bookingService, times(1)).confirm(eq(userId), eq(bookingId));
    }

    @Test
    void cancel_ok() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        BookingDto dto = new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                start,
                end,
                BookingStatus.CANCELLED
        );
        doNothing().when(actorContextResolver).validate(any(), any());
        when(bookingService.cancel(eq(userId), eq(ActorType.STUDENT), eq(bookingId))).thenReturn(dto);

        //when / then
        mockMvc.perform(post("/api/v1/bookings/cancel/{bookingId}", bookingId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .header("X-Actor-Type", ActorType.STUDENT.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId.toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(bookingService, times(1)).cancel(eq(userId), eq(ActorType.STUDENT), eq(bookingId));
    }

    @Test
    void findById_ok() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        BookingDto dto = new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                start,
                end,
                BookingStatus.PENDING
        );
        when(bookingService.findById(eq(bookingId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/bookings/{id}", bookingId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId.toString()));
        verify(bookingService, times(1)).findById(eq(bookingId));
    }

    @Test
    void findAllByTutorId_ok() throws Exception {
        //given
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusHours(1);
        BookingDto dto = new BookingDto(
                bookingId,
                tutorId,
                studentId,
                "url",
                start,
                end,
                BookingStatus.PENDING
        );
        Page<BookingDto> page = new PageImpl<>(
                List.of(dto), PageRequest.of(0, 20, Sort.by("startTime")), 1);
        when(bookingService.findAllByTutorId(eq(tutorId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/bookings/tutor/{id}", tutorId)
                        .with(jwt().jwt(j -> j.subject(userId.toString())))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(dto.id().toString()));
        verify(bookingService, times(1)).findAllByTutorId(eq(tutorId), any());
    }

    @Test
    void deleteById_ok() throws Exception {
        //given
        doNothing().when(actorContextResolver).validate(any(), any());

        //when / then
        mockMvc.perform(delete("/api/v1/bookings/{id}", bookingId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .header("X-Actor-Type", ActorType.STUDENT.name()))
                .andExpect(status().isNoContent());

        verify(bookingService, times(1)).deleteById(eq(bookingId), eq(userId), eq(ActorType.STUDENT));
    }
}