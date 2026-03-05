package org.example.reviewservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.reviewservice.dto.*;
import org.example.reviewservice.security.SecurityConfig;
import org.example.reviewservice.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = ReviewController.class)
class ReviewControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReviewService reviewService;

    private UUID reviewId;
    private UUID bookingId;
    private UUID tutorId;
    private UUID studentId;
    private UUID userId;

    @BeforeEach
    void init() {
        reviewId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        userId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        //given
        CreatingReview creating = new CreatingReview(
                tutorId,
                bookingId,
                5,
                "someText",
                false
        );
        CreatedReview expected = new CreatedReview(
                reviewId,
                tutorId,
                studentId,
                "Sergey",
                bookingId,
                5,
                "someText",
                false,
                Instant.now(),
                Instant.now()
        );
        when(reviewService.save(any(CreatingReview.class), eq(userId))).thenReturn(expected);

        //when / then
        mockMvc.perform(post("/api/v1/reviews")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(expected.id().toString()))
                .andExpect(jsonPath("$.tutor_id").value(expected.tutorId().toString()))
                .andExpect(jsonPath("$.student_id").value(expected.studentId().toString()))
                .andExpect(jsonPath("$.rating").value(expected.rating()))
                .andExpect(jsonPath("$.text").value(expected.text()));
        ArgumentCaptor<CreatingReview> captor = ArgumentCaptor.forClass(CreatingReview.class);
        verify(reviewService, times(1)).save(captor.capture(), eq(userId));
        CreatingReview passed = captor.getValue();
        assertThat(passed.rating()).isEqualTo(creating.rating());
        assertThat(passed.text()).isEqualTo(creating.text());
        assertThat(passed.tutorId()).isEqualTo(creating.tutorId());
    }

    @Test
    void create_validationFails_badRequest() throws Exception {
        //given
        CreatingReview creating = new CreatingReview(
                tutorId,
                bookingId,
                0,
                "someText",
                false
        );

        //when / then
        mockMvc.perform(post("/api/v1/reviews")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void update_dataIsValid_nonAdmin_ok() throws Exception {
        //given
        UpdatingReview updating = new UpdatingReview(
                4,
                "ty",
                true
        );
        UpdatedReview updated = new UpdatedReview(
                reviewId,
                tutorId,
                studentId,
                bookingId,
                4,
                "ty",
                false,
                Instant.now(),
                Instant.now()
        );
        when(reviewService.update(eq(reviewId), eq(userId), any(UpdatingReview.class), eq(false))).thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/reviews/{reviewId}", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reviewId.toString()))
                .andExpect(jsonPath("$.rating").value(updating.rating()))
                .andExpect(jsonPath("$.text").value(updating.text()));
        verify(reviewService, times(1))
                .update(eq(reviewId), eq(userId), any(UpdatingReview.class), eq(false));
    }

    @Test
    void update_validationFails_throwException() throws Exception {
        //given
        UpdatingReview updating = new UpdatingReview(
                0,
                "ty",
                true
        );

        //when /then
        mockMvc.perform(put("/api/v1/reviews/{reviewId}", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reviewService);
    }

    @Test
    void reportReview_success_ok() throws Exception {
        //when //then
        mockMvc.perform(post("/api/v1/reviews/{reviewId}/report", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(reviewService, times(1)).reportReview(eq(userId), eq(reviewId));
    }

    @Test
    void verifyReview_admin_ok() throws Exception {
        //when / then
        mockMvc.perform(post("/api/v1/reviews/{reviewId}/verify", reviewId)
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(reviewService, times(1)).verifiyReview(eq(userId), eq(reviewId));
    }

    @Test
    void verifyReview_notAdmin_forbidden() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/reviews/{reviewId}/verify", reviewId)
                        .with(jwt().jwt(b -> b.subject(userId.toString())
                                        .claim("roles", List.of("STUDENT"))) // Add roles claim
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(reviewService);
    }

    @Test
    void findAllWithStatusReport_admin_returnsPage() throws Exception {
        //given
        ReviewDto dto1 = mock(ReviewDto.class);
        ReviewDto dto2 = mock(ReviewDto.class);
        Page<ReviewDto> page = new PageImpl<>(
                List.of(dto1, dto2),
                PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        when(reviewService.findAllReviewsWithReported(any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/reviews/reported")
                        .with(jwt().jwt(jwt ->
                                jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray());
        verify(reviewService, times(1)).findAllReviewsWithReported(any());
    }

    @Test
    void findById_found_ok() throws Exception {
        //given
        ReviewDto dto = new ReviewDto(
                reviewId,
                tutorId,
                studentId,
                "Mihail",
                bookingId,
                5,
                "someReview",
                true,
                Instant.now(),
                Instant.now()
        );
        when(reviewService.findById(eq(reviewId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reviewId.toString()))
                .andExpect(jsonPath("$.text").value("someReview"));
        verify(reviewService, times(1)).findById(eq(reviewId));
    }

    @Test
    void findAll_returnsPage() throws Exception {
        //given
        ReviewDto dto = new ReviewDto(
                reviewId,
                tutorId,
                studentId,
                "Mihail",
                bookingId,
                5,
                "someReview",
                true,
                Instant.now(),
                Instant.now()
        );
        Page<ReviewDto> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        when(reviewService.findAll(any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/reviews")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .param("page","0")
                        .param("size","20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].text").value("someReview"));
        verify(reviewService, times(1)).findAll(any());
    }

    @Test
    void findAllByTutorId_ok() throws Exception {
        //given
        ReviewDto dto = new ReviewDto(
                reviewId,
                tutorId,
                studentId,
                "Mihail",
                bookingId,
                5,
                "someReview",
                true,
                Instant.now(),
                Instant.now()
        );
        Page<ReviewDto> page = new PageImpl<>(List.of(dto));
        when(reviewService.findAllByTutorId(eq(tutorId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/reviews/by-tutor/{tutorId}", tutorId)
                        .param("page","0").param("size","20")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tutor_id").value(tutorId.toString()))
                .andExpect(jsonPath("$.content[0].text").value("someReview"));
        verify(reviewService, times(1)).findAllByTutorId(eq(tutorId), any());
    }

    @Test
    void findAllByStudentId_ok() throws Exception {
        //given
        ReviewDto dto = new ReviewDto(
                reviewId,
                tutorId,
                studentId,
                "Mihail",
                bookingId,
                5,
                "someReview",
                true,
                Instant.now(),
                Instant.now()
        );
        Page<ReviewDto> page = new PageImpl<>(List.of(dto));
        when(reviewService.findAllByStudentId(eq(studentId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/reviews/by-student/{studentId}", studentId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)))
                        .param("page","0").param("size","20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].student_id").value(studentId.toString()))
                .andExpect(jsonPath("$.content[0].text").value("someReview"));
        verify(reviewService, times(1)).findAllByStudentId(eq(studentId), any());
    }

    @Test
    void delete_admin_true_noContent() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/reviews/{reviewId}", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", "ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
        verify(reviewService, times(1)).deleteById(eq(reviewId), eq(userId), eq(true));
    }

    @Test
    void delete_nonAdmin_noContent() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/reviews/{reviewId}", reviewId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isNoContent());
        verify(reviewService, times(1)).deleteById(eq(reviewId), eq(userId), eq(false));
    }
}