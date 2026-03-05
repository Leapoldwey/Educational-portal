package org.example.aggregatelogserivce.controller;

import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.aggregatelogserivce.exception.BusinessException;
import org.example.aggregatelogserivce.exception.ErrorCode;
import org.example.aggregatelogserivce.service.CentralLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AggregateLogController.class)
class AggregateLogControllerTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    private CentralLogService centralLogService;

    @Test
    void findById_isPresent_returnDto() throws Exception {
        //given
        UUID centralAuditId = UUID.randomUUID();
        CentralAuditDto centralAuditDto = new CentralAuditDto(
                centralAuditId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "",
                "",
                LocalDateTime.now(),
                true
        );

        //when / then
        when(centralLogService.findById(centralAuditId)).thenReturn(centralAuditDto);
        mvc.perform(get("/api/v1/logs/{id}", centralAuditId.toString())
                .with(jwt().jwt(jwt -> jwt.subject(centralAuditId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(centralAuditId.toString()));

    }

    @Test
    void findById_isNotPresent_returnThrows() throws Exception {
        //given
        UUID centralAuditId = UUID.randomUUID();

        when(centralLogService.findById(centralAuditId))
                .thenThrow(new BusinessException(ErrorCode.CENTRAL_AUDIT_NOT_FOUND));

        //when / then
        mvc.perform(get("/api/v1/logs/{id}", centralAuditId.toString())
                        .with(jwt().jwt(jwt -> jwt.subject(centralAuditId.toString())))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_returnDtos() throws Exception {
        //given
        UUID centralAuditId = UUID.randomUUID();
        Page<CentralAuditDto> centralAuditDto = new PageImpl<>(List.of(
                new CentralAuditDto(
                centralAuditId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "",
                "",
                LocalDateTime.now(),
                true
        ), new CentralAuditDto(centralAuditId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "",
                        "",
                        LocalDateTime.now(),
                        true)
        ));

        //when / then
        when(centralLogService.findAll(any(Pageable.class)))
                .thenReturn(centralAuditDto);
        mvc.perform(get("/api/v1/logs")
                .with(jwt().jwt(jwt -> jwt.subject(centralAuditId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(2));
        verify(centralLogService).findAll(any(Pageable.class));
    }
}