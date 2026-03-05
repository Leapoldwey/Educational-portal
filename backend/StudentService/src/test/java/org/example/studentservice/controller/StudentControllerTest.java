package org.example.studentservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.studentservice.dto.LearningGoalsDto;
import org.example.studentservice.dto.PreferredLanguagesDto;
import org.example.studentservice.dto.preference.CreatingStudentPreference;
import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.dto.profile.*;
import org.example.studentservice.security.SecurityConfig;
import org.example.studentservice.service.StudentProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = StudentController.class)
class StudentControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentProfileService studentProfileService;

    private UUID userId;
    private UUID studentProfileId;
    private UUID studentPreferenceId;

    @BeforeEach
    void initIds() {
        userId = UUID.randomUUID();
        studentProfileId = UUID.randomUUID();
        studentPreferenceId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        //given
        CreatingStudentProfile creating = new CreatingStudentProfile(
                "Mihail",
                mock(CreatingStudentPreference.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class)
        );
        CreatedStudentProfile created = new CreatedStudentProfile(
               studentProfileId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now()
        );
        MockMultipartFile jsonPart = new MockMultipartFile("body", "", "application/json",
                objectMapper.writeValueAsBytes(creating));
        MockMultipartFile photo = new MockMultipartFile("photo", "photo.jpg", "image/jpeg", "img".getBytes());
        when(studentProfileService.create(any(UUID.class), any(CreatingStudentProfile.class), any()))
                .thenReturn(created);
        //when /then
        mockMvc.perform(multipart("/api/v1/students")
                        .file(jsonPart)
                        .file(photo)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        verify(studentProfileService).create(eq(userId), any(CreatingStudentProfile.class), any());
    }

    @Test
    void create_withoutPhoto_created() throws Exception {
        CreatingStudentProfile creating = new CreatingStudentProfile(
                "Mihail",
                mock(CreatingStudentPreference.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class)
        );
        CreatedStudentProfile created = new CreatedStudentProfile(
                studentProfileId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now()
        );
        MockMultipartFile jsonPart = new MockMultipartFile("body", "", "application/json",
                objectMapper.writeValueAsBytes(creating));
        when(studentProfileService.create(any(UUID.class), any(CreatingStudentProfile.class), isNull()))
                .thenReturn(created);
        mockMvc.perform(multipart("/api/v1/students")
                        .file(jsonPart)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isCreated());
        verify(studentProfileService).create(eq(userId), any(CreatingStudentProfile.class), isNull());
    }

    @Test
    void create_bindingResultHasErrors_throwsBindException() throws Exception {
        //given
        CreatingStudentProfile creating = new CreatingStudentProfile(
                "Mihail",
                mock(CreatingStudentPreference.class),
                "url",
                "8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class)
        );
        MockMultipartFile jsonPart = new MockMultipartFile("body", "", "application/json",
                objectMapper.writeValueAsBytes(creating));

        //when / then
        mockMvc.perform(multipart("/api/v1/students")
                        .file(jsonPart)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateProfile_dataIsValid_updated() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        UpdatingStudentProfile updating = new UpdatingStudentProfile(
                "Mihail",
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class)
        );
        UpdatedStudentProfile updated = new UpdatedStudentProfile(
                studentProfileId,
                "Mihail",
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        MockMultipartFile jsonPart = new MockMultipartFile("body", "", "application/json",
                objectMapper.writeValueAsBytes(updating));
        when(studentProfileService.updateStudent(any(UUID.class), anyBoolean(), any(UUID.class), any(), any()))
                .thenReturn(updated);

        //when / then
        MockMultipartHttpServletRequestBuilder builder = multipart("/api/v1/students/{id}", id);
        builder.with(request -> { request.setMethod("PUT"); return request; });
        mockMvc.perform(builder
                        .file(jsonPart)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        verify(studentProfileService).updateStudent(eq(id), eq(true), eq(userId), any(), any());
    }

    @Test
    void updateProfile_bindingResultHasErrors_throwsBindException() throws Exception {
        //given
        UpdatingStudentProfile updating = new UpdatingStudentProfile(
                "Mihail",
                "url",
                "8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class)
        );
        MockMultipartFile jsonPart = new MockMultipartFile("body", "", "application/json",
                objectMapper.writeValueAsBytes(updating));

        //when / then
        MockMultipartHttpServletRequestBuilder builder = multipart("/api/v1/students/{id}", studentProfileId);
        builder.with(request -> { request.setMethod("PUT"); return request; });
        mockMvc.perform(builder
                        .file(jsonPart)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAvatarUrl_returnDto() throws Exception {
        //given
        when(studentProfileService.getAvatarUrl(studentProfileId)).thenReturn("http://avatar");

        //when / then
        mockMvc.perform(get("/api/v1/students/{studentId}/avatar/url", studentProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("http://avatar"));
        verify(studentProfileService).getAvatarUrl(studentProfileId);
    }

    @Test
    void updatePreference_valid_updated() throws Exception {
        //given
        UpdatingStudentPreference dto = new UpdatingStudentPreference(
                mock(PreferredLanguagesDto.class),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(2000)
        );
        UpdatedStudentPreference serviceResponse = new UpdatedStudentPreference(
                studentPreferenceId,
                studentProfileId,
                mock(PreferredLanguagesDto.class),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(2000),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(studentProfileService.updatePreference(any(UUID.class), anyBoolean(), any(UUID.class), any()))
                .thenReturn(serviceResponse);

        //when /then
        mockMvc.perform(put("/api/v1/students/{id}/preference", studentPreferenceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(studentProfileService).updatePreference(eq(studentPreferenceId), eq(false), eq(userId), any());
    }


    @Test
    void findPreference_returnDto() throws Exception {
        //given
        StudentPreferenceDto dto = new StudentPreferenceDto(
                studentPreferenceId,
                studentProfileId,
                mock(PreferredLanguagesDto.class),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(2000),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(studentProfileService.findPreferenceForStudent(eq(studentProfileId), eq(userId)))
                .thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/students/{id}/preference", studentProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(studentProfileService).findPreferenceForStudent(eq(studentProfileId), eq(userId));
    }

    @Test
    void myProfile_returnMyProfile() throws Exception {
        StudentProfileDto dto = new StudentProfileDto(
                studentProfileId,
                userId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(studentProfileService.findByUserId(eq(userId))).thenReturn(dto);
        mockMvc.perform(get("/api/v1/students/me")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(studentProfileService).findByUserId(eq(userId));
    }

    @Test
    void findById_admin_ok_and_user_forbidden() throws Exception {
        //given
        StudentProfileDto dto = new StudentProfileDto(
                studentProfileId,
                userId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(studentProfileService.findById(studentProfileId)).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/students/{id}", studentProfileId)  // Use studentProfileId here
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        verify(studentProfileService).findById(studentProfileId);

        //when / then
        mockMvc.perform(get("/api/v1/students/{id}", studentProfileId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
        verify(studentProfileService, times(1)).findById(any());
    }

    @Test
    void findSlimById_ok() throws Exception {
        StudentSlimDto dto = new StudentSlimDto(
                "Valentina",
                "url",
                studentProfileId
        );
        when(studentProfileService.findSlimById(studentProfileId)).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/students/{id}/slim", studentProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(studentProfileService).findSlimById(studentProfileId);
    }

    @Test
    void search_returnSearched() throws Exception {
        //given
        Page<StudentProfileForSearching> page = new PageImpl<>(List.of(mock(StudentProfileForSearching.class)));
        when(studentProfileService.findStudentByName(eq("Valentina"), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/students/search").param("name", "Valentina")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(studentProfileService).findStudentByName(eq("Valentina"), any(Pageable.class));
    }

    @Test
    void findAll_admin_ok_and_user_forbidden() throws Exception {
        //given
        Page<StudentProfileDto> page = new PageImpl<>(List.of(mock(StudentProfileDto.class)));
        when(studentProfileService.findAll(any(Pageable.class))).thenReturn(page);

        //when /then
        mockMvc.perform(get("/api/v1/students")
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles","ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(studentProfileService).findAll(any(Pageable.class));

        //when / then
        mockMvc.perform(get("/api/v1/students")
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void findByUserId_ok() throws Exception {
        //fiven
        StudentProfileDto dto = new StudentProfileDto(
                studentProfileId,
                userId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(studentProfileService.findByUserId(userId)).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/students/by-user/{userId}", userId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(studentProfileService).findByUserId(userId);
    }

    @Test
    void activate_admin_ok_and_user_forbidden() throws Exception {
        StudentProfileDto dto = new StudentProfileDto(
                studentProfileId,
                userId,
                "Mihail",
                mock(StudentPreferenceDto.class),
                "url",
                "8800...",
                "ru",
                "someBio",
                mock(LearningGoalsDto.class),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(studentProfileService.activateStudentProfile(studentProfileId)).thenReturn(dto);

        //when / then
        mockMvc.perform(post("/api/v1/students/{studentId}/activate", studentProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(studentProfileService).activateStudentProfile(studentProfileId);

        //when / then
        mockMvc.perform(post("/api/v1/students/{studentId}/activate", studentProfileId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", List.of("ROLE_USER")))))
                .andExpect(status().isForbidden());
    }

    @Test
    void softDelete_ok_checksArguments() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/students/soft-delete/{id}", studentProfileId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles","ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(studentProfileService).softDeleteById(eq(userId), eq(true), eq(studentProfileId));
    }

    @Test
    void hardDelete_admin_ok_and_user_forbidden() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/students/hard-delete/{id}", studentProfileId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(studentProfileService).hardDeleteById(eq(userId), eq(true), eq(studentProfileId));

        // when / then
        mockMvc.perform(delete("/api/v1/students/hard-delete/{id}", studentProfileId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }
}