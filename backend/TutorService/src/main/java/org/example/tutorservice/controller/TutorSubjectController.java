package org.example.tutorservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.tutorSubject.*;
import org.example.tutorservice.service.TutorSubjectService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tutor-subjects")
public class TutorSubjectController {
    private final TutorSubjectService tutorSubjectService;

    @PostMapping
    public ResponseEntity<CreatedTutorSubject> create(@AuthenticationPrincipal Jwt jwt,
                                                      @Valid
                                                      @RequestBody CreatingTutorSubject creatingTutorExperience,
                                                      BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorSubjectService.create(
                UUID.fromString(jwt.getSubject()),
                creatingTutorExperience),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<UpdatedTutorSubject> update(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable("id") UUID id,
                                                      @Valid
                                                      @RequestBody UpdatingTutorSubject updatingTutorExperience,
                                                      BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorSubjectService.update(
                UUID.fromString(jwt.getSubject()),
                isAdmin(jwt),
                id,
                updatingTutorExperience),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<TutorSubjectDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(tutorSubjectService.findById(id), HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<Page<TutorSubjectDtos>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(tutorSubjectService.findAll(pageable), HttpStatus.OK);
    }

    @DeleteMapping("/soft-delete/{id}")
    public ResponseEntity<Void> softDelete(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable("id") UUID id) {
        tutorSubjectService.softDeleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/hard-delete/{id}")
    public ResponseEntity<Void> hardDelete(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable("id") UUID id) {
        tutorSubjectService.hardDeleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

        return ResponseEntity.noContent().build();
    }

    private boolean isAdmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return false;
        }

        return roles.stream()
                .anyMatch(r -> r.equals("ROLE_ADMIN") || r.equals("ROLE_SUPERADMIN")
                );
    }
}
