package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.tutorSubject.*;
import org.example.tutorservice.service.TutorSubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TutorSubjectController.class)
class TutorSubjectControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TutorSubjectService tutorSubjectService;

    private UUID userId;
    private UUID tutorId;
    private UUID subjectId;
    private UUID tutorSubjectId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        subjectId = UUID.randomUUID();
        tutorSubjectId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        // given
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        CreatedTutorSubject created = new CreatedTutorSubject(
                tutorSubjectId,
                tutorId,
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorSubjectService.create(eq(userId), any(CreatingTutorSubject.class))).thenReturn(created);

        // when / then
        mockMvc.perform(post("/api/v1/tutor-subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());

        verify(tutorSubjectService, times(1)).create(eq(userId), any(CreatingTutorSubject.class));
    }

    @Test
    void create_bindingErrors_throwBadRequest() throws Exception {
        //given
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                "beginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginner" +
                        "beginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );

        // when / then
        mockMvc.perform(post("/api/v1/tutor-subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tutorSubjectService);
    }

    @Test
    void update_dataIsValid_adminTrue_ok() throws Exception {
        // given
        UpdatingTutorSubject updating = new UpdatingTutorSubject(
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        UpdatedTutorSubject updated = new UpdatedTutorSubject(
                tutorSubjectId,
                tutorId,
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorSubjectService.update(eq(userId), eq(true), eq(subjectId), any(UpdatingTutorSubject.class)))
                .thenReturn(updated);

        // when / then
        mockMvc.perform(put("/api/v1/tutor-subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()).claim("roles", List.of("ROLE_ADMIN"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
        verify(tutorSubjectService, times(1)).update(eq(userId), eq(true), eq(subjectId), any(UpdatingTutorSubject.class));
    }

    @Test
    void update_bindingErrors_throwBadRequest() throws Exception {
        //given
        UpdatingTutorSubject updating = new UpdatingTutorSubject(
                subjectId,
                "beginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginner" +
                        "beginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginnerbeginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );

        // when / then
        mockMvc.perform(put("/api/v1/tutor-subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(tutorSubjectService);
    }

    @Test
    void findById_existingId_returnsDto() throws Exception {
        // given
        UUID subjectId = UUID.randomUUID();
        TutorSubjectDto dto = new TutorSubjectDto(
                tutorSubjectId,
                tutorId,
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorSubjectService.findById(subjectId)).thenReturn(dto);

        // when / then
        mockMvc.perform(get("/api/v1/tutor-subjects/{id}", subjectId)
                .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
        verify(tutorSubjectService, times(1)).findById(subjectId);
    }

    @Test
    void findAll_defaultPageable_returnsPage() throws Exception {
        // given
        TutorSubjectDtos item = new TutorSubjectDtos(
                tutorSubjectId,
                tutorId,
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Page<TutorSubjectDtos> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(tutorSubjectService.findAll(any())).thenReturn(page);

        // when / then
        mockMvc.perform(get("/api/v1/tutor-subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        verify(tutorSubjectService, times(1)).findAll(any());
    }

    @Test
    void softDelete_callsService_andReturnsNoContent() throws Exception {
        // when / then
        mockMvc.perform(delete("/api/v1/tutor-subjects/soft-delete/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(tutorSubjectService, times(1))
                .softDeleteById(eq(userId), eq(false), eq(subjectId));
    }

    @Test
    void hardDelete_callsService_andReturnsNoContent() throws Exception {
        // when / then
        mockMvc.perform(delete("/api/v1/tutor-subjects/hard-delete/{id}", subjectId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId.toString()).claim("roles", "ROLE_SUPERADMIN"))))
                .andExpect(status().isNoContent());

        verify(tutorSubjectService, times(1))
                .hardDeleteById(eq(userId), eq(true), eq(subjectId));
    }

    @Test
    void update_nonAdmin_rolePassedAsFalseToService() throws Exception {
        // given
        UpdatingTutorSubject updating = new UpdatingTutorSubject(
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        UpdatedTutorSubject updated = new UpdatedTutorSubject(
                tutorSubjectId,
                tutorId,
                subjectId,
                "beginner",
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorSubjectService.update(eq(userId), eq(false), eq(subjectId), any(UpdatingTutorSubject.class)))
                .thenReturn(updated);

        // when / then
        mockMvc.perform(put("/api/v1/tutor-subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()).claim("roles", List.of("ROLE_TUTOR"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk());

        verify(tutorSubjectService, times(1)).update(eq(userId), eq(false), eq(subjectId), any(UpdatingTutorSubject.class));
    }
}