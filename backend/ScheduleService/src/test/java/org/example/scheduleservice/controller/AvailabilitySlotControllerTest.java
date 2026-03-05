package org.example.scheduleservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.scheduleservice.dto.availability.*;
import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.repository.AvailabilitySlotRepository;
import org.example.scheduleservice.service.AvailabilitySlotService;
import org.example.scheduleservice.service.SlotInstanceService;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AvailabilitySlotController.class)
class AvailabilitySlotControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SlotInstanceService slotInstanceService;
    @MockitoBean
    private AvailabilitySlotService availabilitySlotService;
    @MockitoBean
    private AvailabilitySlotRepository availabilitySlotRepository;

    private UUID userId;
    private UUID tutorId;
    private UUID availabilitySlotId;

    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        availabilitySlotId = UUID.randomUUID();
    }

    @Test
    void create_valid_created() throws Exception {
        //given
        CreatingAvailabilitySlot creating = new CreatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        CreatedAvailabilitySlot created = new CreatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        when(availabilitySlotService.create(eq(userId), any(CreatingAvailabilitySlot.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/availability")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.id().toString()))
                .andExpect(jsonPath("$.tutor_id").value(created.tutorId().toString()));
        verify(availabilitySlotService, times(1))
                .create(eq(userId), any(CreatingAvailabilitySlot.class));
    }

    @Test
    void create_alreadyExists_throwException() throws Exception {
        //given
        CreatingAvailabilitySlot creating = new CreatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        when(availabilitySlotRepository.existsOverlapping(
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0))).thenThrow(new BusinessException(ErrorCode.TIME_ALREADY_BOOKED));
        when(availabilitySlotService.create(eq(userId), any(CreatingAvailabilitySlot.class)))
                .thenThrow(new BusinessException(ErrorCode.TIME_ALREADY_BOOKED));

        //when / then
        mockMvc.perform(post("/api/v1/availability")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_valid_ok() throws Exception {
        //given
        UpdatingAvailabilitySlot updating = new UpdatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        UpdatedAvailabilitySlot updated = new UpdatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true

        );
        when(availabilitySlotService.update(eq(availabilitySlotId), eq(userId), any(UpdatingAvailabilitySlot.class)))
                .thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/availability/{availabilitySlotId}", availabilitySlotId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(availabilitySlotId.toString()));

        verify(availabilitySlotService, times(1))
                .update(eq(availabilitySlotId), eq(userId), any(UpdatingAvailabilitySlot.class));
    }

    @Test
    void update_alreadyExists_throws() throws Exception {
        //given
        UpdatingAvailabilitySlot updating = new UpdatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        UpdatedAvailabilitySlot updated = new UpdatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true

        );
        when(availabilitySlotService.update(eq(availabilitySlotId), eq(userId), any(UpdatingAvailabilitySlot.class)))
                .thenThrow(new BusinessException(ErrorCode.TIME_ALREADY_BOOKED));

        //when / then
        mockMvc.perform(put("/api/v1/availability/{availabilitySlotId}", availabilitySlotId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findById_ok() throws Exception {
        //given
        AvailabilitySlotDto dto = new AvailabilitySlotDto(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        when(availabilitySlotService.findById(eq(availabilitySlotId))).thenReturn(dto);

        //when /then
        mockMvc.perform(get("/api/v1/availability/{availabilitySlotId}", availabilitySlotId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(availabilitySlotId.toString()))
                .andExpect(jsonPath("$.day_of_week").value(DayOfWeek.FRIDAY.toString()));
        verify(availabilitySlotService, times(1)).findById(eq(availabilitySlotId));
    }

    @Test
    void findAvailableByTutor_ok() throws Exception {
        //given
        SlotInstanceDto slotInstanceDto = new SlotInstanceDto(
                availabilitySlotId,
                tutorId,
                LocalDate.now(),
                LocalDateTime.now(),
                LocalDateTime.now(),
                "PENDING"
        );
        Page<SlotInstanceDto> page = new PageImpl<>(
                List.of(slotInstanceDto), PageRequest.of(0, 20, Sort.by("date")
                .ascending()), 1);
        when(slotInstanceService.findAvailableByTutorAndDateRange(eq(tutorId), any(), any(), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/availability/available/by-tutor/{tutorId}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString())))
                        .param("from", LocalDate.now().toString())
                        .param("to", LocalDate.now().plusDays(7).toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk());
        verify(slotInstanceService, times(1))
                .findAvailableByTutorAndDateRange(eq(tutorId), any(), any(), any());
    }

    @Test
    void findAllById_ok() throws Exception {
        //given
        AvailabilitySlotDto dto = new AvailabilitySlotDto(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                true
        );
        Page<AvailabilitySlotDto> page = new PageImpl<>(List.of(dto));
        when(availabilitySlotService.findAllByTutorId(eq(tutorId), any())).thenReturn(page);

        //when /then
        mockMvc.perform(get("/api/v1/availability/by-tutor/{tutorId}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString())))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tutor_id").value(tutorId.toString()));
        verify(availabilitySlotService, times(1)).findAllByTutorId(eq(tutorId), any());
    }

    @Test
    void deleteById_ok() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/availability/{availabilitySlotId}", availabilitySlotId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR"))))
                .andExpect(status().isNoContent());

        verify(availabilitySlotService, times(1)).deleteById(eq(availabilitySlotId), eq(userId));
    }
}