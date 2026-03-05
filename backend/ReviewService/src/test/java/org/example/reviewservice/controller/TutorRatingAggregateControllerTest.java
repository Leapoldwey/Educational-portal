package org.example.reviewservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.reviewservice.dto.TutorRatingAggregateDto;
import org.example.reviewservice.service.TutorRatingAggregateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TutorRatingAggregateController.class)
class TutorRatingAggregateControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TutorRatingAggregateService aggregateService;

    @Test
    void getRating_exists_ok() throws Exception {
        //given
        UUID tutorId = UUID.randomUUID();
        TutorRatingAggregateDto dto = new TutorRatingAggregateDto(
                tutorId,
                BigDecimal.TWO,
                5,
                Instant.now()
        );
        when(aggregateService.findByTutorId(eq(tutorId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/aggregates/{tutorId}/rating", tutorId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString()))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(String.valueOf(MediaType.APPLICATION_JSON)))
                .andExpect(jsonPath("$.tutor_id").value(tutorId.toString()))
                .andExpect(jsonPath("$.avg_rating").value(2))
                .andExpect(jsonPath("$.reviews_count").value(5));
    }
}