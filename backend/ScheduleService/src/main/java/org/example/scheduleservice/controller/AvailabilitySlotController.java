package org.example.scheduleservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.availability.*;
import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.example.scheduleservice.service.AvailabilitySlotService;
import org.example.scheduleservice.service.SlotInstanceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/availability")
@Tag(name = "Слоты доступности", description = "Конкретные слоты времени")
public class AvailabilitySlotController {
    private final SlotInstanceService slotInstanceService;
    private final AvailabilitySlotService availabilitySlotService;

    @PostMapping
    public ResponseEntity<CreatedAvailabilitySlot> create(@AuthenticationPrincipal Jwt jwt,
                                                          @RequestBody CreatingAvailabilitySlot slot) {
        return new ResponseEntity<>(availabilitySlotService.create(
                UUID.fromString(jwt.getSubject()),
                slot),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{availabilitySlotId}")
    public ResponseEntity<UpdatedAvailabilitySlot> update(@AuthenticationPrincipal Jwt jwt,
                                                          @PathVariable UUID availabilitySlotId,
                                                          @RequestBody UpdatingAvailabilitySlot slot) {
        return new ResponseEntity<>(availabilitySlotService.update(
                availabilitySlotId,
                UUID.fromString(jwt.getSubject()),
                slot),
                HttpStatus.OK
        );
    }

    @GetMapping("/{availabilitySlotId}")
    public ResponseEntity<AvailabilitySlotDto> findById(@PathVariable UUID availabilitySlotId) {
        return new ResponseEntity<>(availabilitySlotService.findById(availabilitySlotId), HttpStatus.OK);
    }

    @GetMapping("/available/by-tutor/{tutorId}")
    public ResponseEntity<Page<SlotInstanceDto>> findAvailableByTutor(
            @PathVariable UUID tutorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = "date", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(
                slotInstanceService.findAvailableByTutorAndDateRange(tutorId, from, to, pageable)
        );
    }

    @GetMapping("/by-tutor/{tutorId}")
    public ResponseEntity<Page<AvailabilitySlotDto>> findAllById(
            @PathVariable UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(availabilitySlotService.findAllByTutorId(tutorId, pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{availabilitySlotId}")
    public ResponseEntity<Void> deleteById(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID availabilitySlotId) {
        availabilitySlotService.deleteById(availabilitySlotId, UUID.fromString(jwt.getSubject()));

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
