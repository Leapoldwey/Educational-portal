package org.example.scheduleservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.scheduleservice.dto.weeklyAvailability.*;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;
import org.example.scheduleservice.service.WeeklyAvailabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(controllers = WeeklyAvailabilityController.class)
class WeeklyAvailabilityControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WeeklyAvailabilityService weeklyAvailabilityService;

    private UUID userId;
    private UUID weeklyId;
    private UUID tutorId;
    private UUID slotId;
    private LocalTime startTime;
    private LocalTime endTime;
    
    
    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        weeklyId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        startTime = LocalTime.now();
        endTime = LocalTime.now().plusHours(1);
        slotId = UUID.randomUUID();
    }
    
    @Test
    void create_valid_created() throws Exception {
        //given
        CreatingWeeklyAvailability dto = new CreatingWeeklyAvailability(
                List.of()
        );
        CreatedWeeklyAvailability created = new CreatedWeeklyAvailability(
                weeklyId,
                tutorId,
                List.of()
        );
        when(weeklyAvailabilityService.upsert(eq(userId), any(CreatingWeeklyAvailability.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/weekly")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.id().toString()));
        verify(weeklyAvailabilityService, times(1))
                .upsert(eq(userId), any(CreatingWeeklyAvailability.class));
    }

    @Test
    void update_isVaild_updated() throws Exception {
        //given
        UpdatingWeeklyAvailability dto = new UpdatingWeeklyAvailability(List.of());
        UpdatedWeeklyAvailability updated = new UpdatedWeeklyAvailability(
                weeklyId,
                tutorId,
                List.of()
        );
        when(weeklyAvailabilityService.update(eq(weeklyId), eq(userId), any(UpdatingWeeklyAvailability.class))).thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/weekly/{weeklyId}", weeklyId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(weeklyId.toString()));

        verify(weeklyAvailabilityService, times(1))
                .update(eq(weeklyId), eq(userId), any(UpdatingWeeklyAvailability.class));
    }

    @Test
    void updateTimeSlot_vaild_updated() throws Exception {
        //given
        UpdatingWeeklyTimeSlot dto = new UpdatingWeeklyTimeSlot(
                weeklyId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime
        );
        UpdatedWeeklyTimeSlot updated = new UpdatedWeeklyTimeSlot(
                slotId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime
        );
        when(weeklyAvailabilityService.updateTimeSlot(eq(weeklyId), eq(slotId), eq(userId), any(UpdatingWeeklyTimeSlot.class)))
                .thenReturn(updated);

        //when / then
        mockMvc.perform(patch("/api/v1/weekly/{weeklyId}/time-slots/{slotId}", weeklyId, slotId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
        verify(weeklyAvailabilityService, times(1))
                .updateTimeSlot(eq(weeklyId), eq(slotId), eq(userId), any(UpdatingWeeklyTimeSlot.class));
    }

    @Test
    void findById_ok() throws Exception {
        //given
        WeeklyAvailabilityDto dto = new WeeklyAvailabilityDto(
                weeklyId,
                tutorId,
                List.of()
        );
        when(weeklyAvailabilityService.findById(eq(weeklyId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/weekly/{weeklyId}", weeklyId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(weeklyId.toString()));
        verify(weeklyAvailabilityService, times(1)).findById(eq(weeklyId));
    }

    @Test
    void findAllByTutorId_ok() throws Exception {
        //given
        WeeklyAvailabilityDto dto = new WeeklyAvailabilityDto(
                weeklyId,
                tutorId,
                List.of()
        );
        Page<WeeklyAvailabilityDto> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1);
        when(weeklyAvailabilityService.findAllByTutorId(eq(tutorId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/weekly/by-tutor/{tutorId}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString())))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(dto.id().toString()));
        verify(weeklyAvailabilityService, times(1)).findAllByTutorId(eq(tutorId), any());
    }

    @Test
    void delete_ok() throws Exception {
        //when /then
        mockMvc.perform(delete("/api/v1/weekly/{weeklyId}", weeklyId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR"))))
                .andExpect(status().isNoContent());

        verify(weeklyAvailabilityService, times(1)).deleteById(eq(weeklyId), eq(userId));
    }
}