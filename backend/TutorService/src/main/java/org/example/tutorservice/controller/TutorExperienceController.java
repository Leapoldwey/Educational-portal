package org.example.tutorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.experience.*;
import org.example.tutorservice.service.TutorExperienceService;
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
@RequestMapping("/api/v1/experiences")
@Tag(name = "Опыт работы", description = "Опыт репетиторов")
public class TutorExperienceController {
    private final TutorExperienceService tutorExperienceService;

    @PostMapping
    public ResponseEntity<CreatedTutorExperience> create(@AuthenticationPrincipal Jwt jwt,
                                                        @Valid
                                                        @RequestBody CreatingTutorExperience creatingTutorExperience,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorExperienceService.create(
                UUID.fromString(jwt.getSubject()), creatingTutorExperience),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<UpdatedTutorExperience> update(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable("id") UUID id,
                                                         @Valid
                                                         @RequestBody UpdatingTutorExperience updatingTutorExperience,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorExperienceService.update(
                UUID.fromString(jwt.getSubject()),
                isAdmin(jwt),
                id,
                updatingTutorExperience),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<TutorExperienceDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(tutorExperienceService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/tutor/{id}")
    public ResponseEntity<Page<TutorExperienceDto>> findAllByTutorId(@PathVariable("id") UUID id,
            @PageableDefault(size = 20, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(tutorExperienceService.findAllByTutorId(id, pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) {
        tutorExperienceService.deleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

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
