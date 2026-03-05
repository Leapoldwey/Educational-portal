package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.experience.*;
import org.example.tutorservice.service.TutorExperienceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TutorExperienceController.class)
class TutorExperienceControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TutorExperienceService tutorExperienceService;

    private UUID userId;
    private UUID tutorId;
    private UUID tutorExperienceId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        tutorExperienceId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        //given
        CreatingTutorExperience creatingTutorExperience = new CreatingTutorExperience(
                "middle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );
        CreatedTutorExperience createdTutorExperience = new CreatedTutorExperience(
                tutorExperienceId,
                tutorId,
                "middle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );
        when(tutorExperienceService.create(eq(userId), any())).thenReturn(createdTutorExperience);

        //when
        mockMvc.perform(post("/api/v1/experiences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingTutorExperience))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isCreated());
        verify(tutorExperienceService, times(1)).create(eq(userId), any());
    }

    @Test
    void create_bindingErrors_badRequest() throws Exception {
        //given
        CreatingTutorExperience creatingTutorExperience = new CreatingTutorExperience(
                "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddle" +
                        "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddle" +
                        "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );

        //when / then
        mockMvc.perform(post("/api/v1/experiences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingTutorExperience))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(tutorExperienceService);
    }

    @Test
    void update_dataIsValid_updated() throws Exception {
        //given
        UpdatingTutorExperience updatingTutorExperience = new UpdatingTutorExperience(
                "middle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );
        UpdatedTutorExperience updatedTutorExperience = new UpdatedTutorExperience(
                tutorExperienceId,
                tutorId,
                "middle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );
        when(tutorExperienceService.update(eq(userId), eq(false), eq(tutorExperienceId), any()))
                .thenReturn(updatedTutorExperience);

        //when / then
        mockMvc.perform(put("/api/v1/experiences/{id}", tutorExperienceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatingTutorExperience))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorExperienceService, times(1))
                .update(eq(userId), eq(false), eq(tutorExperienceId), any());
    }

    @Test
    void update_bindingErrors_badRequest() throws Exception {
        //given
        UpdatingTutorExperience updatingTutorExperience = new UpdatingTutorExperience(
                "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddle" +
                        "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddle" +
                        "middlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddlemiddl",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );

        //when /then
        mockMvc.perform(put("/api/v1/experiences/{id}", tutorExperienceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatingTutorExperience))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(tutorExperienceService);
    }

    @Test
    void findById_returnDto() throws Exception {
        //given
        TutorExperienceDto dto = new TutorExperienceDto(
                tutorExperienceId,
                tutorId,
                "middle",
                "oooTech",
                LocalDate.now().minusYears(1),
                null,
                "developer",
                null
        );
        when(tutorExperienceService.findById(eq(tutorExperienceId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/experiences/{id}", tutorExperienceId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorExperienceService, times(1)).findById(eq(tutorExperienceId));
    }

    @Test
    void findAllByTutorId_returnsPage() throws Exception {
        //given
        TutorExperienceDto dto = mock(TutorExperienceDto.class);
        Page<TutorExperienceDto> page = new PageImpl<>(List.of(dto));
        when(tutorExperienceService.findAllByTutorId(eq(tutorId), any(Pageable.class)))
                .thenReturn(page);

        //when/ then
        mockMvc.perform(get("/api/v1/experiences/tutor/{id}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorExperienceService, times(1))
                .findAllByTutorId(eq(tutorId), any(org.springframework.data.domain.Pageable.class));
    }

    @Test
    void deleteById_exists_noContent() throws Exception {
        //given
        doNothing().when(tutorExperienceService).deleteById(eq(userId), eq(false), eq(tutorExperienceId));

        //when / then
        mockMvc.perform(delete("/api/v1/experiences/{id}", tutorExperienceId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());

        verify(tutorExperienceService, times(1))
                .deleteById(eq(userId), eq(false), eq(tutorExperienceId));
    }

    @Test
    void deleteById_noContent() throws Exception {
        //given
        doNothing().when(tutorExperienceService).deleteById(eq(userId), eq(true), eq(tutorExperienceId));

        //when / /then
        mockMvc.perform(delete("/api/v1/experiences/{id}", tutorExperienceId)
                        .with(jwt().jwt(jwt -> {
                            jwt.claim("sub", userId.toString());
                            jwt.claim("roles", List.of("ROLE_SUPERADMIN"));
                        })))
                .andExpect(status().isNoContent());
        verify(tutorExperienceService, times(1))
                .deleteById(eq(userId), eq(true), eq(tutorExperienceId));
    }
}