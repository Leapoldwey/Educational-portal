package org.example.scheduleservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.scheduleservice.dto.studentReminder.*;
import org.example.scheduleservice.service.StudentReminderService;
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

@WebMvcTest(controllers = StudentReminderController.class)
class StudentReminderControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentReminderService studentReminderService;

    private UUID userId;
    private UUID studentReminderId;
    private UUID studentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        studentReminderId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        startTime = LocalDateTime.now();
        endTime = LocalDateTime.now().plusHours(1);
    }

    @Test
    void create_valid_created() throws Exception {
        CreatingStudentReminder creating = new CreatingStudentReminder(
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        CreatedStudentReminder created = new CreatedStudentReminder(
                studentReminderId,
                studentId,
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        when(studentReminderService.create(eq(userId), any(CreatingStudentReminder.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/reminders")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.id().toString()));

        verify(studentReminderService, times(1)).create(eq(userId), any(CreatingStudentReminder.class));
    }

    @Test
    void create_validationFails_badRequest() throws Exception {
        //given
        CreatingStudentReminder creating = new CreatingStudentReminder(
                startTime,
                endTime,
                "invalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitle" +
                        "invalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitleinvalidTitle",
                "someNotes"
        );

        //when / then
        mockMvc.perform(post("/api/v1/reminders")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(studentReminderService);
    }

    @Test
    void update_dataVaild_updated() throws Exception {
        //given
        UpdatingStudentReminder updating = new UpdatingStudentReminder(
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        UpdatedStudentReminder updated = new UpdatedStudentReminder(
                studentReminderId,
                studentId,
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        when(studentReminderService.update(eq(studentReminderId), eq(userId), any(UpdatingStudentReminder.class)))
                .thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/reminders/{studentReminderId}", studentReminderId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(studentReminderId.toString()));
        verify(studentReminderService, times(1))
                .update(eq(studentReminderId), eq(userId), any(UpdatingStudentReminder.class));
    }

    @Test
    void findById_ok() throws Exception {
        //given
        StudentReminderDto dto = new StudentReminderDto(
                studentReminderId,
                studentId,
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        when(studentReminderService.findById(eq(studentReminderId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/reminders/{id}", studentReminderId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(studentReminderId.toString()));
        verify(studentReminderService, times(1)).findById(eq(studentReminderId));
    }

    @Test
    void findAllByStudentId_ok() throws Exception {
        //given
        StudentReminderDto dto = new StudentReminderDto(
                studentReminderId,
                studentId,
                startTime,
                endTime,
                "title",
                "someNotes"
        );
        Page<StudentReminderDto> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 20, Sort.by("startTime")), 1);
        when(studentReminderService.findAllByStudentId(eq(userId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/reminders/by-student")
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(dto.id().toString()));
        verify(studentReminderService, times(1)).findAllByStudentId(eq(userId), any());
    }

    @Test
    void delete_ok() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/reminders/{id}", studentReminderId)
                        .with(jwt().jwt(b -> b.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isNoContent());

        verify(studentReminderService, times(1)).deleteById(eq(studentReminderId), eq(userId));
    }
}