package org.example.scheduleservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.weeklyAvailability.*;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;
import org.example.scheduleservice.service.WeeklyAvailabilityService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/weekly")
@Tag(name = "Недельная доступность", description = "Расписание по дням недели")
public class WeeklyAvailabilityController {
    private final WeeklyAvailabilityService weeklyAvailabilityService;

    @PostMapping
    public ResponseEntity<CreatedWeeklyAvailability> create(@AuthenticationPrincipal Jwt jwt,
                                                            @RequestBody CreatingWeeklyAvailability dto,
                                                            BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

       return new ResponseEntity<>(weeklyAvailabilityService.upsert(
               UUID.fromString(jwt.getSubject()),
               dto),
               HttpStatus.CREATED
       );
    }

    @PutMapping("/{id}")
    public ResponseEntity<UpdatedWeeklyAvailability> update(@AuthenticationPrincipal Jwt jwt,
                                                            @PathVariable("id") UUID availabilityId,
                                                            @Valid
                                                            @RequestBody UpdatingWeeklyAvailability dto,
                                                            BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(weeklyAvailabilityService.update(
                availabilityId,
                UUID.fromString(jwt.getSubject()),
                dto),
                HttpStatus.OK
        );
    }

    @PatchMapping("/{id}/time-slots/{slotId}")
    public ResponseEntity<UpdatedWeeklyTimeSlot> updateTimeSlot(@AuthenticationPrincipal Jwt jwt,
                                                                @PathVariable("id") UUID availabilityId,
                                                                @PathVariable("slotId") UUID slotId,
                                                                @RequestBody UpdatingWeeklyTimeSlot dto) {
        return new ResponseEntity<>(weeklyAvailabilityService.updateTimeSlot(
                availabilityId,
                slotId,
                UUID.fromString(jwt.getSubject()),
                dto),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<WeeklyAvailabilityDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(weeklyAvailabilityService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/by-tutor/{tutorId}")
    public ResponseEntity<Page<WeeklyAvailabilityDto>> findAllByTutorId(@PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(weeklyAvailabilityService.findAllByTutorId(tutorId, pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable("id") UUID availabilityId) {
        weeklyAvailabilityService.deleteById(availabilityId, UUID.fromString(jwt.getSubject()));

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
