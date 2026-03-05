package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.subject.*;
import org.example.tutorservice.security.SecurityConfig;
import org.example.tutorservice.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.core.Is.is;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = SubjectController.class)
class SubjectControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SubjectService subjectService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private UUID userId;
    private UUID subjectId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        subjectId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        //given
        CreatingSubject creating = new CreatingSubject(
                "math",
                "math",
                "school program"
        );
        CreatedSubject created = new CreatedSubject(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(subjectService.create(any(CreatingSubject.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType
                                .APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(created.id().toString())))
                .andExpect(jsonPath("$.name", is("math")))
                .andExpect(jsonPath("$.code", is("math.code")));
        verify(subjectService, times(1)).create(any(CreatingSubject.class));
    }

    @Test
    void create_userIsNotAdmin_throwException() throws Exception {
        //given
        CreatingSubject creating = new CreatingSubject(
                "math",
                "math",
                "school program"
        );
        CreatedSubject created = new CreatedSubject(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(subjectService.create(any(CreatingSubject.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType
                                .APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_bindingErrors_throwBadRequest() throws Exception {
        //given
        CreatingSubject creating = new CreatingSubject(
                "",
                "math",
                "school program"
        );

        mockMvc.perform(post("/api/v1/subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(subjectService);
    }

    @Test
    void update_dataIsValid_ok() throws Exception {
        //given
        UpdatingSubject updating = new UpdatingSubject(
                "math",
                "math",
                "school program"
        );
        UpdatedSubject updated = new UpdatedSubject(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(subjectService.update(eq(subjectId), any(UpdatingSubject.class))).thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(subjectId.toString())))
                .andExpect(jsonPath("$.name", is("math")))
                .andExpect(jsonPath("$.code", is("math.code")));
        verify(subjectService, times(1)).update(eq(subjectId), any(UpdatingSubject.class));
    }

    @Test
    void update_bindingErrors_throwBadRequest() throws Exception {
        //given
        UpdatingSubject updating = new UpdatingSubject(
                "",
                "math",
                "school program"
        );

        //when / then
        mockMvc.perform(put("/api/v1/subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(subjectService);
    }

    @Test
    void findById_found_returnDto() throws Exception {
        //given
        SubjectDto dto = new SubjectDto(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        //when
        when(subjectService.findById(subjectId)).thenReturn(dto);

        //then
        mockMvc.perform(get("/api/v1/subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(subjectId.toString())))
                .andExpect(jsonPath("$.name", is("math")))
                .andExpect(jsonPath("$.code", is("math.code")));
        verify(subjectService, times(1)).findById(subjectId);
    }

    @Test
    void findByCode_found_returnDto() throws Exception {
        //given
        SubjectDto dto = new SubjectDto(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        //when
        when(subjectService.findByCode(dto.code())).thenReturn(dto);

        mockMvc.perform(get("/api/v1/subjects/code/{code}", dto.code())
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(subjectId.toString())))
                .andExpect(jsonPath("$.name", is("math")))
                .andExpect(jsonPath("$.code", is("math.code")));
        verify(subjectService, times(1)).findByCode("math.code");
    }

    @Test
    void findAll_pageablePassed_ok() throws Exception {
        //given
        SubjectDto dto = new SubjectDto(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Page<SubjectDto> page = new PageImpl<>(List.of(dto));

        //when
        when(subjectService.findAll(any(Pageable.class))).thenReturn(page);

        //then
        mockMvc.perform(get("/api/v1/subjects")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "createdAt,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(subjectId.toString())));
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(subjectService).findAll(pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assert captured.getPageSize() == 1;
        assert captured.getPageNumber() == 0;
        assert captured.getSort().stream().anyMatch(o -> o.getProperty().equals("createdAt"));
    }

    @Test
    void findSubjectByName_return_Dto() throws Exception {
        //given
        String searchName = "math";
        SubjectDto dto = new SubjectDto(
                subjectId,
                "math.code",
                "math",
                "math",
                "school program",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        Page<SubjectDto> page = new PageImpl<>(List.of(dto));

        //when
        when(subjectService.findSubjectByName(eq(searchName), any(Pageable.class))).thenReturn(page);

        //then
        mockMvc.perform(get("/api/v1/subjects/search")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .param("name", searchName)
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk());
        verify(subjectService, times(1)).findSubjectByName(eq(searchName), any(Pageable.class));
    }

    @Test
    void deleteById_noContent_andServiceCalled() throws Exception {
        //given
        doNothing().when(subjectService).deleteById(subjectId);

        //when / then
        mockMvc.perform(delete("/api/v1/subjects/{id}", subjectId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isNoContent());
        verify(subjectService, times(1)).deleteById(subjectId);
    }
}