package org.example.aggregatelogserivce.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.aggregatelogserivce.service.CentralLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/logs")
@Tag(name = "Логи", description = "Агрегированные аудит-логи")
public class AggregateLogController {
    private final CentralLogService centralLogService;

    @GetMapping("/{id}")
    public ResponseEntity<CentralAuditDto> findById(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(centralLogService.findById(id));
    }

    @GetMapping
    public ResponseEntity<Page<CentralAuditDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(centralLogService.findAll(pageable));
    }
}
