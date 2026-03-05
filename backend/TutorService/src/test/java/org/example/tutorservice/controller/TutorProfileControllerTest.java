package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.LocationDto;
import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.enums.ProfileStatus;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.service.TutorProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(controllers = TutorProfileController.class)
class TutorProfileControllerTest {
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TutorProfileService tutorProfileService;

    private UUID userId;
    private UUID tutorId;
    private UUID tutorProfileId;

    @BeforeEach
    public void setup() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        tutorProfileId = UUID.randomUUID();
    }

    @Test
    void createTutorProfile_dataIsValid_created() throws Exception {
        //given
        CreatingTutorProfile creatingTutorProfile = new CreatingTutorProfile(
                "Mihail",
                null,
                "http://avatar",
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true
        );
        CreatedTutorProfile createdTutorProfile = new CreatedTutorProfile(
                tutorProfileId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                LocalDateTime.now()
        );
        when(tutorProfileService.create(eq(userId), any(), any())).thenReturn(createdTutorProfile);
        MockMultipartFile bodyPart = new MockMultipartFile(
                "body",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(creatingTutorProfile)
        );
        MockMultipartFile photoPart = new MockMultipartFile(
                "photo",
                "avatar.jpg",
                MediaType.IMAGE_PNG_VALUE,
                "image".getBytes()
        );

        //when / then
        mockMvc.perform(multipart("/api/v1/tutors")
                        .file(bodyPart)
                        .file(photoPart)
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isCreated());
        verify(tutorProfileService, times(1)).create(eq(userId), any(), any());
    }

    @Test
    void createTutorProfile_bindingErrors_badRequest() throws Exception {
        //given
        CreatingTutorProfile creatingTutorProfile = new CreatingTutorProfile(
                "Mihail",
                null,
                "http://avatar",
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "mmmmmmmmmmmmmmmmmmmmmmmmmmmmm",
                true
        );
        MockMultipartFile invalidBody = new MockMultipartFile(
                "body",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(creatingTutorProfile)
        );

        mockMvc.perform(multipart("/api/v1/tutors")
                        .file(invalidBody)
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tutorProfileService);
    }

    @Test
    void updateTutorProfile_dataIsValid_updated() throws Exception {
        //given
        UpdatingTutorProfile updatingTutorProfile = new UpdatingTutorProfile(
                "Mihail",
                null,
                "http://avatar",
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true
        );
        UpdatedTutorProfile updatedTutorProfile = new UpdatedTutorProfile(
                tutorProfileId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.update(eq(userId), eq(false), eq(tutorProfileId), any(), any()))
                .thenReturn(updatedTutorProfile);
        MockMultipartFile bodyPart = new MockMultipartFile(
                "body",
                "",
                "application/json",
                objectMapper.writeValueAsBytes(updatingTutorProfile)
        );

        //when  / then
        mockMvc.perform(multipart("/api/v1/tutors/{id}", tutorProfileId)
                        .file(bodyPart)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1))
                .update(eq(userId), eq(false), eq(tutorProfileId), any(), any());
    }

    @Test
    void getAvatarUrl_returnsUrl() throws Exception {
        //given
        String url = "https://example/avatar.jpg";
        when(tutorProfileService.getAvatarUrl(eq(tutorId))).thenReturn(url);

        //when / then
        mockMvc.perform(get("/api/v1/tutors/{tutorId}/avatar/url", tutorId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(url));
        verify(tutorProfileService, times(1)).getAvatarUrl(eq(tutorId));
    }

    @Test
    void activateTutorProfile_admin_activated() throws Exception {
        TutorProfileDto dto = new TutorProfileDto(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.activateTutorProfile(eq(tutorId))).thenReturn(dto);

        //when / then
        mockMvc.perform(post("/api/v1/tutors/{tutorId}/activate", tutorId)
                        .with(jwt().authorities(() -> "ROLE_ADMIN")))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1)).activateTutorProfile(eq(tutorId));
    }

    @Test
    void activateAll_adminFlagTrue_activated() throws Exception {
        //given
        doNothing().when(tutorProfileService).activateAllTutors(eq(true));

        //when / then
        mockMvc.perform(post("/api/v1/tutors/activate")
                        .with(jwt().jwt(jwt -> {
                            jwt.claim("sub", userId.toString());
                            jwt.claim("roles", List.of("ROLE_ADMIN"));
                        })))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1)).activateAllTutors(eq(true));
    }

    @Test
    void myProfile_returnsProfile() throws Exception {
        TutorProfileDto dto = new TutorProfileDto(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.findByUserId(eq(userId))).thenReturn(dto);

        //when /then
        mockMvc.perform(get("/api/v1/tutors/me")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(tutorProfileService, times(1)).findByUserId(eq(userId));
    }

    @Test
    void findAllTutorProfiles_returnsPage() throws Exception {
        TutorProfileDtos dtos = new TutorProfileDtos(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Page<TutorProfileDtos> page = new PageImpl<>(List.of(dtos));
        when(tutorProfileService.findAllTutorProfile(any(Pageable.class)))
                .thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/tutors")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1))
                .findAllTutorProfile(any(Pageable.class));
    }

    @Test
    void findAllTutorsByStatus_admin_Dtos() throws Exception {
        TutorProfileDtos dtos = new TutorProfileDtos(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Page<TutorProfileDtos> page = new PageImpl<>(List.of(dtos));
        when(tutorProfileService.findAllTutorsByStatus(any(), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/tutors/status")
                        .param("status", "ACTIVE")
                        .with(jwt().authorities(() -> "ROLE_ADMIN")))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1))
                .findAllTutorsByStatus(any(), any(Pageable.class));
    }

    @Test
    void findById_internal_returnsDto() throws Exception {
        TutorProfileDto dto = new TutorProfileDto(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.findTutorById(eq(tutorId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/tutors/{id}/internal", tutorId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(tutorProfileService, times(1)).findTutorById(eq(tutorId));
    }

    @Test
    void findById_externalWithJwt_returnsDto() throws Exception {
        TutorProfileDto dto = new TutorProfileDto(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.findTutorProfileById(eq(userId), eq(tutorProfileId), any())).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/tutors/{id}", tutorProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1))
                .findTutorProfileById(eq(userId), eq(tutorProfileId), any());
    }

    @Test
    void findByUserId_returnsDto() throws Exception {
        TutorProfileDto dto = new TutorProfileDto(
                tutorProfileId,
                userId,
                "Mihail",
                "http://avatar",
                null,
                4,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "someText",
                BigDecimal.valueOf(800),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.DRAFT,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorProfileService.findByUserId(eq(userId))).thenReturn(dto);

        //then / then
        mockMvc.perform(get("/api/v1/tutors/by-user/{userId}", userId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(tutorProfileService, times(1)).findByUserId(eq(userId));
    }

    @Test
    void softDeleteTutorProfile_callsService() throws Exception {
        //given
        doNothing().when(tutorProfileService).softDelete(eq(userId), eq(false), eq(tutorProfileId));

        //when / then
        mockMvc.perform(delete("/api/v1/tutors/soft-delete/{id}", tutorProfileId.toString())
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(tutorProfileService, times(1))
                .softDelete(eq(userId), eq(false), eq(tutorProfileId));
    }

    @Test
    void hardDeleteTutorProfile_callsService() throws Exception {
        // given
        doNothing().when(tutorProfileService).hardDelete(eq(userId), eq(false), eq(tutorProfileId));

        //when / then
        mockMvc.perform(delete("/api/v1/tutors/hard-delete/{id}", tutorProfileId.toString())
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(tutorProfileService, times(1))
                .hardDelete(eq(userId), eq(false), eq(tutorProfileId));
    }

    @Test
    void softDeleteTutorProfile_admin_passesTrue() throws Exception {
        //given
        doNothing().when(tutorProfileService).softDelete(eq(userId), eq(true), eq(tutorProfileId));

        //when / then
        mockMvc.perform(delete("/api/v1/tutors/soft-delete/{id}", tutorProfileId.toString())
                        .with(jwt().jwt(jwt -> {
                            jwt.claim("sub", userId.toString());
                            jwt.claim("roles", List.of("ROLE_ADMIN"));
                        })))
                .andExpect(status().isNoContent());
        verify(tutorProfileService, times(1)).softDelete(eq(userId), eq(true), eq(tutorProfileId));
    }
}