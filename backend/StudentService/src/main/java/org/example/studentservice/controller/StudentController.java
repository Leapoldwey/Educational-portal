package org.example.studentservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.dto.profile.*;
import org.example.studentservice.service.StudentProfileService;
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
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/students")
@Tag(name = "Студенты", description = "Профили, предпочтения, поиск")
public class StudentController {
    private final StudentProfileService studentProfileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CreatedStudentProfile> create(@AuthenticationPrincipal Jwt jwt,
                                                        @Valid
                                                        @RequestPart("body")
                                                        CreatingStudentProfile creatingStudentProfile,
                                                        @RequestPart(value = "photo", required = false)
                                                            MultipartFile photo,
                                                        BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(studentProfileService.create(
                UUID.fromString(jwt.getSubject()),
                creatingStudentProfile,
                photo),
                HttpStatus.CREATED
        );
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedStudentProfile> updateProfile(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable("id") UUID id,
                                                               @Valid
                                                               @RequestPart(value = "body") UpdatingStudentProfile dto,
                                                               BindingResult bindingResult,
                                                               @RequestPart(value = "photo", required = false)
                                                                   MultipartFile photo) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(studentProfileService.updateStudent(
                id,
                isAdmin(jwt),
                UUID.fromString(jwt.getSubject()),
                dto,
                photo),
                HttpStatus.OK
        );
    }

    @GetMapping("/{studentId}/avatar/url")
    public ResponseEntity<Map<String,String>> getAvatarUrl(@PathVariable UUID studentId) {
        String url = studentProfileService.getAvatarUrl(studentId);

        return ResponseEntity.ok(Map.of("url", url));
    }

    @PutMapping("/{id}/preference")
    public ResponseEntity<UpdatedStudentPreference> updatePreference(@AuthenticationPrincipal Jwt jwt,
                                                                     @PathVariable("id") UUID id,
                                                                     @Valid
                                                                     @RequestBody UpdatingStudentPreference dto,
                                                                     BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(studentProfileService.updatePreference(
                id,
                isAdmin(jwt),
                UUID.fromString(jwt.getSubject()),
                dto),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}/preference")
    public ResponseEntity<StudentPreferenceDto> findPreference(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable("id") UUID id) {
        return new ResponseEntity<>(studentProfileService.findPreferenceForStudent(
                id,
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @GetMapping("/me")
    public ResponseEntity<StudentProfileDto> myProfile(@AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(studentProfileService.findByUserId(
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN') or hasAuthority('SCOPE_internal')")
    public ResponseEntity<StudentProfileDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(studentProfileService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/{id}/slim")
    public ResponseEntity<StudentSlimDto> findSlimById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(studentProfileService.findSlimById(id), HttpStatus.OK);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<StudentProfileForSearching>> findStudentByName(
            @RequestParam("name") String name,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(
                studentProfileService.findStudentByName(
                        name,
                        pageable
                ),
                HttpStatus.OK
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<StudentProfileDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(studentProfileService.findAll(pageable), HttpStatus.OK);
    }

    @GetMapping("/by-user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN') or hasAuthority('SCOPE_internal')")
    public ResponseEntity<StudentProfileDto> findByUserId(@PathVariable("userId") UUID userId) {
        return new ResponseEntity<>(studentProfileService.findByUserId(userId), HttpStatus.OK);
    }

    @PostMapping("/{studentId}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<StudentProfileDto> activateStudentProfile(@PathVariable("studentId") UUID studentId) {
        return new ResponseEntity<>(studentProfileService.activateStudentProfile(studentId), HttpStatus.OK);
    }

    @DeleteMapping("/soft-delete/{id}")
    public ResponseEntity<Void> softDelete(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable("id") UUID id) {
        studentProfileService.softDeleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/hard-delete/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> hardDelete(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable("id") UUID id) {
        studentProfileService.hardDeleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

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
