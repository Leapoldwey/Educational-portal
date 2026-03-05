package org.example.scheduleservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.studentReminder.*;
import org.example.scheduleservice.service.StudentReminderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/api/v1/reminders")
@Tag(name = "Напоминания", description = "Напоминания студентам о занятиях")
public class StudentReminderController {
    private final StudentReminderService studentReminderService;

    @PostMapping
    public ResponseEntity<CreatedStudentReminder> create(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid
                                                         @RequestBody CreatingStudentReminder creatingStudentReminder,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(studentReminderService.create(
                UUID.fromString(jwt.getSubject()),
                creatingStudentReminder),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{studentReminderId}")
    public ResponseEntity<UpdatedStudentReminder> update(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable UUID studentReminderId,
                                                         @RequestBody UpdatingStudentReminder updatingStudentReminder,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(
                studentReminderService.update(
                        studentReminderId,
                        UUID.fromString(jwt.getSubject()),
                        updatingStudentReminder),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudentReminderDto> findByID(@PathVariable UUID id) {
        return new ResponseEntity<>(
                studentReminderService.findById(id),
                HttpStatus.OK
        );
    }

    @GetMapping("/by-student")
    public ResponseEntity<Page<StudentReminderDto>> findAllByStudentId(@AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(
                studentReminderService.findAllByStudentId(UUID.fromString(jwt.getSubject()), pageable),
                HttpStatus.OK
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        studentReminderService.deleteById(id, UUID.fromString(jwt.getSubject()));

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
