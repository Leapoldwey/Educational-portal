package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.service.TutorSearchService;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TutorSearchController.class)
class TutorSearchControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TutorSearchService searchService;

    @Test
    void search_validRequest_returnsPage() throws Exception {
        // given
        TutorSearchResultDto result = new TutorSearchResultDto(
                UUID.randomUUID(),
                "Mihail",
                1400.00,
                BigDecimal.valueOf(5),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                List.of(),
                "Ekaterinburg"
        );
        Page<TutorSearchResultDto> page = new PageImpl<>(List.of(result), PageRequest.of(0, 20), 1);
        when(searchService.search(any(TutorSearchRequest.class))).thenReturn(page);
        TutorSearchRequest request = new TutorSearchRequest(
                "Mihail",
                Set.of(),
                Set.of(),
                "beginner",
                Set.of(),
                BigDecimal.valueOf(400),
                BigDecimal.valueOf(2000),
                BigDecimal.valueOf(2000),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "middle",
                null,
                0,
                20
        );

        // when / then
        mockMvc.perform(post("/api/v1/tutors/search")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void autocomplete_withQuery_returnsList() throws Exception {
        // given
        TutorSearchResultDto dto = new TutorSearchResultDto(
                UUID.randomUUID(),
                "Mihail",
                1600.00,
                BigDecimal.valueOf(5),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                List.of(),
                "Ekaterinburg"
        );
        when(searchService.autocomplete("abc")).thenReturn(List.of(dto));

        // when / then
        mockMvc.perform(get("/api/v1/tutors/autocomplete")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .param("q", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }
}