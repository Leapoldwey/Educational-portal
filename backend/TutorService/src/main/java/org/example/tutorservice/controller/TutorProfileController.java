package org.example.tutorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.enums.ProfileStatus;
import org.example.tutorservice.service.TutorProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@RequestMapping("/api/v1/tutors")
@Tag(name = "Профили репетиторов", description = "CRUD профилей, аватары, активация")
public class TutorProfileController {
    private final TutorProfileService tutorProfileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CreatedTutorProfile> createTutorProfile(@AuthenticationPrincipal Jwt jwt,
                                                                  @Valid
                                                                  @RequestPart("body")
                                                                  CreatingTutorProfile creatingTutorProfile,
                                                                  BindingResult bindingResult,
                                                                  @RequestPart(value = "photo", required = false)
                                                                      MultipartFile photo) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(
                tutorProfileService.create(UUID.fromString(jwt.getSubject()), creatingTutorProfile, photo),
                HttpStatus.CREATED
        );
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTutorProfile> updateTutorProfile(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable("id") UUID tutorProfileId,
                                                                  @Valid
                                                                  @RequestPart(value = "body")
                                                                      UpdatingTutorProfile updatedTutorProfile,
                                                                  BindingResult bindingResult,
                                                                  @RequestPart(value = "photo", required = false)
                                                                      MultipartFile photo) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(
                tutorProfileService.update(
                        UUID.fromString(jwt.getSubject()),
                        isAdmin(jwt),
                        tutorProfileId,
                        updatedTutorProfile,
                        photo),
                HttpStatus.OK
        );
    }

    @GetMapping("/{tutorId}/avatar/url")
    public ResponseEntity<Map<String,String>> getAvatarUrl(@PathVariable UUID tutorId) {
        String url = tutorProfileService.getAvatarUrl(tutorId);

        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/{tutorId}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<TutorProfileDto> activateTutorProfile(@PathVariable("tutorId") UUID tutorId) {
        return new ResponseEntity<>(tutorProfileService.activateTutorProfile(tutorId), HttpStatus.OK);
    }

    @PostMapping("/activate")
    public ResponseEntity<Void> activateAll(@AuthenticationPrincipal Jwt jwt) {
        tutorProfileService.activateAllTutors(isAdmin(jwt));

        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<TutorProfileDto> myProfile(@AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(tutorProfileService.findByUserId(UUID.fromString(jwt.getSubject())), HttpStatus.OK);
    }

    @GetMapping()
    public ResponseEntity<Page<TutorProfileDtos>> findAllTutorProfiles(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(tutorProfileService.findAllTutorProfile(pageable), HttpStatus.OK);
    }

    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<TutorProfileDtos>> findAllTutorsByStatus(
            @RequestParam("status") ProfileStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(tutorProfileService.findAllTutorsByStatus(status, pageable), HttpStatus.OK);
    }

    @GetMapping("/{id}/internal")
    public ResponseEntity<TutorProfileDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(tutorProfileService.findTutorById(id), HttpStatus.OK);
    }


    @GetMapping("/{id}")
    public ResponseEntity<TutorProfileDto> findById(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable UUID id, HttpServletRequest request) {
        return new ResponseEntity<>(tutorProfileService.findTutorProfileById(
                UUID.fromString(jwt.getSubject()), id, request),
                HttpStatus.OK);
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<TutorProfileDto> findByUserId(@PathVariable UUID userId) {
        TutorProfileDto dto = tutorProfileService.findByUserId(userId);
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/soft-delete/{id}")
    public ResponseEntity<Void> softDeleteTutorProfile(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        tutorProfileService.softDelete(UUID.fromString(jwt.getSubject()), isAdmin(jwt), UUID.fromString(id));
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @DeleteMapping("/hard-delete/{id}")
    public ResponseEntity<Void> hardDeleteTutorProfile(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        tutorProfileService.hardDelete(UUID.fromString(jwt.getSubject()), isAdmin(jwt), UUID.fromString(id));
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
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
